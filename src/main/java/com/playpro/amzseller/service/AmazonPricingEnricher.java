package com.playpro.amzseller.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.playpro.amzseller.client.AmazonPricingClient;
import com.playpro.amzseller.config.AmazonSpApiProperties;
import com.playpro.amzseller.dto.AmazonListedProductDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Enriches listed products with getCompetitivePricing only.
 * Your Price comes from the listings search response (offers[].price), not getPricing.
 */
@Component
public class AmazonPricingEnricher {

    private static final Logger log = LoggerFactory.getLogger(AmazonPricingEnricher.class);

    private final AmazonPricingClient pricingClient;
    private final AmazonSpApiProperties properties;

    public AmazonPricingEnricher(AmazonPricingClient pricingClient, AmazonSpApiProperties properties) {
        this.pricingClient = pricingClient;
        this.properties = properties;
    }

    public void enrich(List<AmazonListedProductDto> items) {
        if (items == null || items.isEmpty()) {
            return;
        }

        String marketplaceId = properties.getMarketplaceId();
        List<String> asins = new ArrayList<>();
        for (AmazonListedProductDto item : items) {
            if (StringUtils.hasText(item.getAsin())) {
                asins.add(item.getAsin());
            }
        }

        Map<String, CompetitiveOffer> competitiveByAsin = new HashMap<>();
        Map<String, CompetitiveOffer> competitiveBySku = new HashMap<>();

        try {
            JsonNode competitive = pricingClient.getCompetitivePricingByAsins(marketplaceId, asins);
            parseCompetitivePrices(competitive, competitiveByAsin, competitiveBySku);
        } catch (Exception ex) {
            log.warn("getCompetitivePricing enrichment failed: {}", ex.getMessage());
        }

        for (AmazonListedProductDto item : items) {
            CompetitiveOffer competitive = null;
            if (StringUtils.hasText(item.getAsin())) {
                competitive = competitiveByAsin.get(normalize(item.getAsin()));
            }
            if (competitive == null && StringUtils.hasText(item.getSku())) {
                competitive = competitiveBySku.get(normalize(item.getSku()));
            }
            if (competitive != null) {
                item.setCompetitivePrice(competitive.amount);
                item.setCompetitivePriceCurrency(competitive.currency);
                item.setCompetitiveSellerId(competitive.sellerId);
                item.setCompetitiveBelongsToYou(competitive.belongsToYou);
                item.setCompetitiveSellerLabel(buildSellerLabel(competitive));
            }
        }
    }

    private static void parseCompetitivePrices(
            JsonNode root,
            Map<String, CompetitiveOffer> byAsin,
            Map<String, CompetitiveOffer> bySku) {
        if (root == null) {
            return;
        }
        JsonNode payload = root.path("payload");
        if (!payload.isArray()) {
            return;
        }
        for (JsonNode entry : payload) {
            String asin = text(entry.path("ASIN"));
            String sku = text(entry.path("SellerSKU"));
            if (!StringUtils.hasText(sku)) {
                sku = text(entry.path("Product").path("Identifiers").path("SKUIdentifier").path("SellerSKU"));
            }
            JsonNode prices = entry.path("Product").path("CompetitivePricing").path("CompetitivePrices");
            if (!prices.isArray() || prices.isEmpty()) {
                continue;
            }
            JsonNode chosen = prices.get(0);
            for (JsonNode priceNode : prices) {
                String id = text(priceNode.path("CompetitivePriceId"));
                if ("1".equals(id)) {
                    chosen = priceNode;
                    break;
                }
            }
            Money money = moneyOf(chosen.path("Price").path("ListingPrice"));
            if (money == null) {
                money = moneyOf(chosen.path("Price").path("LandedPrice"));
            }
            if (money == null) {
                continue;
            }
            CompetitiveOffer offer = new CompetitiveOffer();
            offer.amount = money.amount;
            offer.currency = money.currency;
            offer.sellerId = firstNonBlank(
                    text(chosen.path("sellerId")),
                    text(chosen.path("SellerId")),
                    text(entry.path("Product").path("Identifiers").path("SKUIdentifier").path("SellerId")));
            if (chosen.path("belongsToRequester").isBoolean()) {
                offer.belongsToYou = chosen.path("belongsToRequester").asBoolean();
            }
            if (StringUtils.hasText(asin)) {
                byAsin.put(normalize(asin), offer);
            }
            if (StringUtils.hasText(sku)) {
                bySku.put(normalize(sku), offer);
            }
        }
    }

    private static String buildSellerLabel(CompetitiveOffer offer) {
        if (Boolean.TRUE.equals(offer.belongsToYou)) {
            return StringUtils.hasText(offer.sellerId) ? "you (" + offer.sellerId + ")" : "you";
        }
        if (StringUtils.hasText(offer.sellerId)) {
            return offer.sellerId;
        }
        if (Boolean.FALSE.equals(offer.belongsToYou)) {
            return "competitor";
        }
        return null;
    }

    private static Money moneyOf(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        JsonNode amountNode = node.path("Amount");
        if (amountNode.isMissingNode() || amountNode.isNull()) {
            amountNode = node.path("amount");
        }
        if (amountNode.isMissingNode() || amountNode.isNull()) {
            amountNode = node.path("value_with_tax");
        }
        if (amountNode.isMissingNode() || amountNode.isNull()) {
            return null;
        }
        BigDecimal amount;
        try {
            amount = amountNode.isNumber()
                    ? amountNode.decimalValue()
                    : new BigDecimal(amountNode.asText());
        } catch (Exception ex) {
            return null;
        }
        Money money = new Money();
        money.amount = amount;
        money.currency = firstNonBlank(
                text(node.path("CurrencyCode")),
                text(node.path("currencyCode")),
                text(node.path("currency")));
        if (!StringUtils.hasText(money.currency)) {
            money.currency = "INR";
        }
        return money;
    }

    private static String text(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull() || !node.isTextual()) {
            return null;
        }
        String value = node.asText();
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private static String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (StringUtils.hasText(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase();
    }

    private static final class Money {
        private BigDecimal amount;
        private String currency;
    }

    private static final class CompetitiveOffer {
        private BigDecimal amount;
        private String currency;
        private String sellerId;
        private Boolean belongsToYou;
    }
}
