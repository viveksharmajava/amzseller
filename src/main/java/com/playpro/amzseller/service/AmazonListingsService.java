package com.playpro.amzseller.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.playpro.amzseller.client.AmazonListingsClient;
import com.playpro.amzseller.config.AmazonSpApiProperties;
import com.playpro.amzseller.dto.AmazonListedProductDto;
import com.playpro.amzseller.dto.AmazonProductListResponse;
import com.playpro.amzseller.dto.UpdateListingPriceRequest;
import com.playpro.amzseller.dto.UpdateListingPriceResponse;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class AmazonListingsService {

    private final AmazonListingsClient listingsClient;
    private final AmazonPricingEnricher pricingEnricher;
    private final AmazonSpApiProperties properties;

    public AmazonListingsService(
            AmazonListingsClient listingsClient,
            AmazonPricingEnricher pricingEnricher,
            AmazonSpApiProperties properties) {
        this.listingsClient = listingsClient;
        this.pricingEnricher = pricingEnricher;
        this.properties = properties;
    }

    public AmazonProductListResponse listProducts(
            Integer pageSize,
            String pageToken,
            String sku,
            String status) {

        if (!properties.isEnabled()) {
            throw new IllegalStateException("Amazon SP-API integration is disabled");
        }

        int size = pageSize == null ? 20 : pageSize;
        if (properties.useDemoListings()) {
            return demoResponse(size, sku, status);
        }

        String sellerId = properties.getSellerId();
        if (!StringUtils.hasText(sellerId)) {
            throw new IllegalStateException(
                    "amazon.spapi.seller-id is required to list Amazon products. "
                            + "Find it in Seller Central (Merchant Token / Seller ID).");
        }

        List<String> withStatus = null;
        if (StringUtils.hasText(status)) {
            withStatus = List.of(status.trim().toUpperCase(Locale.ROOT));
        }

        String identifiers = StringUtils.hasText(sku) ? sku.trim() : null;
        String identifiersType = identifiers != null ? "SKU" : null;

        JsonNode root = listingsClient.searchListingsItems(
                sellerId.trim(),
                properties.getMarketplaceId(),
                size,
                pageToken,
                identifiers,
                identifiersType,
                withStatus,
                "lastUpdatedDate",
                "DESC");

        AmazonProductListResponse response = new AmazonProductListResponse();
        response.setMarketplaceId(properties.getMarketplaceId());
        response.setSellerId(sellerId.trim());
        response.setDemo(false);
        response.setSource("amazon-sp-api");
        response.setNumberOfResults(asInt(root.path("numberOfResults")));
        response.setNextToken(textOrNull(root.path("pagination").path("nextToken")));
        response.setPreviousToken(textOrNull(root.path("pagination").path("previousToken")));
        List<AmazonListedProductDto> items = mapItems(root.path("items"));
        pricingEnricher.enrich(items);
        response.setItems(items);
        return response;
    }

    public JsonNode marketplaceParticipations() {
        if (properties.useDemoListings()) {
            throw new IllegalStateException(
                    "LWA client-id/client-secret not configured. "
                            + "Set AMAZON_CLIENT_ID and AMAZON_CLIENT_SECRET to call live SP-API.");
        }
        return listingsClient.getMarketplaceParticipations();
    }

    /**
     * Update Your Price via patchListingsItem merge on purchasable_offer.our_price.
     * See https://developer-docs.amazon.com/sp-api/docs/manage-purchasable-offer
     */
    public UpdateListingPriceResponse updateListingPrice(String sku, UpdateListingPriceRequest request) {
        if (!properties.isEnabled()) {
            throw new IllegalStateException("Amazon SP-API integration is disabled");
        }
        if (!StringUtils.hasText(sku)) {
            throw new IllegalArgumentException("sku is required");
        }
        if (request == null || request.getPrice() == null) {
            throw new IllegalArgumentException("price is required");
        }
        if (request.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("price must be greater than zero");
        }

        String sellerId = properties.getSellerId();
        if (!StringUtils.hasText(sellerId)) {
            throw new IllegalStateException("amazon.spapi.seller-id is required to update listing price");
        }

        String currency = StringUtils.hasText(request.getCurrency())
                ? request.getCurrency().trim().toUpperCase(Locale.ROOT)
                : "INR";
        String productType = StringUtils.hasText(request.getProductType())
                ? request.getProductType().trim()
                : "PRODUCT";
        String marketplaceId = properties.getMarketplaceId();
        String skuTrimmed = sku.trim();

        if (properties.useDemoListings()) {
            UpdateListingPriceResponse demo = new UpdateListingPriceResponse();
            demo.setSku(skuTrimmed);
            demo.setPrice(request.getPrice());
            demo.setCurrency(currency);
            demo.setStatus("ACCEPTED");
            demo.setSubmissionId("demo-submission");
            return demo;
        }

        ObjectNode body = buildPricePatchBody(marketplaceId, currency, productType, request.getPrice());
        JsonNode amazonResponse = listingsClient.patchListingsItem(
                sellerId.trim(), skuTrimmed, marketplaceId, body);

        UpdateListingPriceResponse response = new UpdateListingPriceResponse();
        response.setSku(skuTrimmed);
        response.setPrice(request.getPrice());
        response.setCurrency(currency);
        response.setStatus(textOrNull(amazonResponse.path("status")));
        response.setSubmissionId(textOrNull(amazonResponse.path("submissionId")));
        response.setAmazonResponse(amazonResponse);

        String status = response.getStatus();
        if (status != null && "INVALID".equalsIgnoreCase(status)) {
            throw new IllegalStateException(
                    "Amazon rejected price update for SKU " + skuTrimmed + ": "
                            + summarizeIssues(amazonResponse.path("issues")));
        }
        return response;
    }

    private static ObjectNode buildPricePatchBody(
            String marketplaceId,
            String currency,
            String productType,
            BigDecimal price) {
        JsonNodeFactory factory = JsonNodeFactory.instance;

        ObjectNode scheduleSlot = factory.objectNode();
        scheduleSlot.put("value_with_tax", price);

        ArrayNode schedule = factory.arrayNode();
        schedule.add(scheduleSlot);

        ObjectNode ourPriceBlock = factory.objectNode();
        ourPriceBlock.set("schedule", schedule);

        ArrayNode ourPrice = factory.arrayNode();
        ourPrice.add(ourPriceBlock);

        ObjectNode offer = factory.objectNode();
        offer.put("marketplace_id", marketplaceId);
        offer.put("currency", currency);
        offer.put("audience", "ALL");
        offer.set("our_price", ourPrice);

        ArrayNode offerValue = factory.arrayNode();
        offerValue.add(offer);

        ObjectNode patch = factory.objectNode();
        patch.put("op", "merge");
        patch.put("path", "/attributes/purchasable_offer");
        patch.set("value", offerValue);

        ArrayNode patches = factory.arrayNode();
        patches.add(patch);

        ObjectNode body = factory.objectNode();
        body.put("productType", productType);
        body.set("patches", patches);
        return body;
    }

    private static String summarizeIssues(JsonNode issues) {
        if (issues == null || !issues.isArray() || issues.isEmpty()) {
            return "no issue details returned";
        }
        List<String> parts = new ArrayList<>();
        for (JsonNode issue : issues) {
            String code = textOrNull(issue.path("code"));
            String message = textOrNull(issue.path("message"));
            if (message != null) {
                parts.add(code != null ? code + ": " + message : message);
            }
        }
        return parts.isEmpty() ? issues.toString() : String.join("; ", parts);
    }

    private List<AmazonListedProductDto> mapItems(JsonNode itemsNode) {
        List<AmazonListedProductDto> items = new ArrayList<>();
        if (itemsNode == null || !itemsNode.isArray()) {
            return items;
        }
        for (JsonNode item : itemsNode) {
            items.add(mapItem(item));
        }
        return items;
    }

    private AmazonListedProductDto mapItem(JsonNode item) {
        AmazonListedProductDto dto = new AmazonListedProductDto();
        dto.setSku(textOrNull(item.path("sku")));

        JsonNode summaries = item.path("summaries");
        JsonNode summary = summaries.isArray() && summaries.size() > 0 ? summaries.get(0) : null;
        if (summary != null) {
            dto.setAsin(textOrNull(summary.path("asin")));
            dto.setProductType(textOrNull(summary.path("productType")));
            dto.setConditionType(textOrNull(summary.path("conditionType")));
            dto.setItemName(textOrNull(summary.path("itemName")));
            dto.setMarketplaceId(textOrNull(summary.path("marketplaceId")));
            dto.setCreatedDate(textOrNull(summary.path("createdDate")));
            dto.setLastUpdatedDate(textOrNull(summary.path("lastUpdatedDate")));
            JsonNode statusNode = summary.path("status");
            if (statusNode.isArray()) {
                List<String> statuses = new ArrayList<>();
                for (JsonNode s : statusNode) {
                    if (s.isTextual()) {
                        statuses.add(s.asText());
                    }
                }
                dto.setStatusList(statuses);
                dto.setStatus(String.join(", ", statuses));
            }
            JsonNode mainImage = summary.path("mainImage");
            dto.setMainImageUrl(textOrNull(mainImage.path("link")));
        }

        if (!StringUtils.hasText(dto.getItemName())) {
            dto.setItemName(firstAttributeText(item.path("attributes"), "item_name"));
        }
        if (!StringUtils.hasText(dto.getBrand())) {
            dto.setBrand(firstAttributeText(item.path("attributes"), "brand"));
        }
        if (!StringUtils.hasText(dto.getAsin())) {
            dto.setAsin(firstAttributeText(item.path("attributes"), "merchant_suggested_asin"));
        }
        if (!StringUtils.hasText(dto.getProductType())) {
            JsonNode productTypes = item.path("productTypes");
            if (productTypes.isArray() && productTypes.size() > 0) {
                dto.setProductType(textOrNull(productTypes.get(0).path("productType")));
            }
        }

        // Your Price: listings offers[].price (prefer B2C), then purchasable_offer our_price value_with_tax
        applyListingPriceFromItem(dto, item);
        applyMaximumRetailPriceFromItem(dto, item);
        return dto;
    }

    private static void applyListingPriceFromItem(AmazonListedProductDto dto, JsonNode item) {
        MoneyFromNode money = extractOffersPrice(item.path("offers"));
        if (money == null) {
            money = extractPurchasableOfferPrice(item.path("attributes").path("purchasable_offer"));
        }
        if (money != null) {
            dto.setListingPrice(money.amount);
            dto.setListingPriceCurrency(money.currency);
        }
    }

    /**
     * Parse attributes.purchasable_offer[].maximum_retail_price[].schedule[].value_with_tax
     */
    private static void applyMaximumRetailPriceFromItem(AmazonListedProductDto dto, JsonNode item) {
        JsonNode purchasableOffers = item.path("attributes").path("purchasable_offer");
        if (purchasableOffers == null || !purchasableOffers.isArray()) {
            return;
        }
        for (JsonNode offer : purchasableOffers) {
            String currency = firstText(offer.path("currency"), offer.path("CurrencyCode"), offer.path("currencyCode"));
            MoneyFromNode mrp = extractScheduleValueWithTax(offer.path("maximum_retail_price"), currency);
            if (mrp != null) {
                dto.setMaximumRetailPrice(mrp.amount);
                dto.setMaximumRetailPriceCurrency(mrp.currency);
                return;
            }
        }
    }

    /**
     * Parse attributes.purchasable_offer → our_price / discounted_price → schedule → value_with_tax.
     */
    private static MoneyFromNode extractPurchasableOfferPrice(JsonNode purchasableOffers) {
        if (purchasableOffers == null || !purchasableOffers.isArray() || purchasableOffers.isEmpty()) {
            return null;
        }
        for (JsonNode offer : purchasableOffers) {
            String currency = firstText(offer.path("currency"), offer.path("CurrencyCode"), offer.path("currencyCode"));
            MoneyFromNode discounted = extractScheduleValueWithTax(offer.path("discounted_price"), currency);
            if (discounted != null) {
                return discounted;
            }
            MoneyFromNode ourPrice = extractScheduleValueWithTax(offer.path("our_price"), currency);
            if (ourPrice != null) {
                return ourPrice;
            }
            // Some payloads put value_with_tax directly under the offer
            BigDecimal direct = decimalOrNull(offer.path("value_with_tax"));
            if (direct != null) {
                return new MoneyFromNode(direct, currency != null ? currency : "INR");
            }
        }
        return null;
    }

    private static MoneyFromNode extractScheduleValueWithTax(JsonNode priceBlocks, String currencyFallback) {
        if (priceBlocks == null || !priceBlocks.isArray()) {
            return null;
        }
        for (JsonNode block : priceBlocks) {
            JsonNode schedule = block.path("schedule");
            if (schedule.isArray()) {
                for (JsonNode slot : schedule) {
                    BigDecimal value = decimalOrNull(slot.path("value_with_tax"));
                    if (value == null) {
                        value = decimalOrNull(slot.path("value_with_tax_amount"));
                    }
                    if (value == null) {
                        value = decimalOrNull(slot.path("value"));
                    }
                    if (value != null) {
                        String currency = firstText(slot.path("currency"), block.path("currency"));
                        if (!StringUtils.hasText(currency)) {
                            currency = currencyFallback;
                        }
                        return new MoneyFromNode(value, StringUtils.hasText(currency) ? currency : "INR");
                    }
                }
            }
            BigDecimal direct = decimalOrNull(block.path("value_with_tax"));
            if (direct != null) {
                String currency = firstText(block.path("currency"));
                if (!StringUtils.hasText(currency)) {
                    currency = currencyFallback;
                }
                return new MoneyFromNode(direct, StringUtils.hasText(currency) ? currency : "INR");
            }
        }
        return null;
    }

    /**
     * Parse listings offers[] — prefer offerType B2C:
     * "price":{"currency":"INR","currencyCode":"INR","amount":"4990.0"}
     */
    private static MoneyFromNode extractOffersPrice(JsonNode offers) {
        if (offers == null || !offers.isArray() || offers.isEmpty()) {
            return null;
        }
        MoneyFromNode fallback = null;
        for (JsonNode offer : offers) {
            MoneyFromNode money = moneyFromOfferNode(offer);
            if (money == null) {
                continue;
            }
            String offerType = firstText(offer.path("offerType"), offer.path("OfferType"));
            if (offerType != null && "B2C".equalsIgnoreCase(offerType)) {
                return money;
            }
            if (fallback == null) {
                fallback = money;
            }
        }
        return fallback;
    }

    private static MoneyFromNode moneyFromOfferNode(JsonNode offer) {
        JsonNode price = offer.path("price");
        BigDecimal amount = decimalOrNull(price.path("amount"));
        if (amount == null) {
            amount = decimalOrNull(price.path("Amount"));
        }
        if (amount == null) {
            amount = decimalOrNull(price.path("value_with_tax"));
        }
        if (amount == null) {
            return null;
        }
        String currency = firstText(
                price.path("currencyCode"),
                price.path("CurrencyCode"),
                price.path("currency"),
                offer.path("currency"));
        return new MoneyFromNode(amount, currency != null ? currency : "INR");
    }

    private static BigDecimal decimalOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        try {
            if (node.isNumber()) {
                return node.decimalValue();
            }
            if (node.isTextual() && StringUtils.hasText(node.asText())) {
                return new BigDecimal(node.asText().trim());
            }
        } catch (Exception ignored) {
            return null;
        }
        return null;
    }

    private static String firstText(JsonNode... nodes) {
        if (nodes == null) {
            return null;
        }
        for (JsonNode node : nodes) {
            if (node == null) {
                continue;
            }
            if (node.isTextual() && StringUtils.hasText(node.asText())) {
                return node.asText().trim();
            }
        }
        return null;
    }

    private static final class MoneyFromNode {
        private final BigDecimal amount;
        private final String currency;

        private MoneyFromNode(BigDecimal amount, String currency) {
            this.amount = amount;
            this.currency = currency;
        }
    }

    private static String firstAttributeText(JsonNode attributes, String key) {
        if (attributes == null || !attributes.has(key)) {
            return null;
        }
        JsonNode values = attributes.path(key);
        if (values.isArray() && values.size() > 0) {
            JsonNode first = values.get(0);
            if (first.has("value") && first.path("value").isTextual()) {
                return first.path("value").asText();
            }
            if (first.isTextual()) {
                return first.asText();
            }
        }
        if (values.isTextual()) {
            return values.asText();
        }
        return null;
    }

    private AmazonProductListResponse demoResponse(int pageSize, String sku, String status) {
        List<AmazonListedProductDto> all = demoItems();
        if (StringUtils.hasText(sku)) {
            String needle = sku.trim().toLowerCase(Locale.ROOT);
            all = all.stream()
                    .filter(p -> p.getSku() != null && p.getSku().toLowerCase(Locale.ROOT).contains(needle))
                    .collect(Collectors.toList());
        }
        if (StringUtils.hasText(status)) {
            String st = status.trim().toUpperCase(Locale.ROOT);
            all = all.stream()
                    .filter(p -> p.getStatusList() != null && p.getStatusList().contains(st))
                    .collect(Collectors.toList());
        }
        int size = Math.min(Math.max(pageSize, 1), 20);
        List<AmazonListedProductDto> page = all.size() <= size ? all : all.subList(0, size);
        for (AmazonListedProductDto item : page) {
            if (item.getListingPrice() == null) {
                item.setListingPrice(new BigDecimal("999.00"));
                item.setListingPriceCurrency("INR");
            }
            if (item.getCompetitivePrice() == null) {
                item.setCompetitivePrice(new BigDecimal("949.00"));
                item.setCompetitivePriceCurrency("INR");
                item.setCompetitiveSellerId("A_COMPETITOR");
                item.setCompetitiveBelongsToYou(false);
                item.setCompetitiveSellerLabel("A_COMPETITOR");
            }
            if (item.getMaximumRetailPrice() == null) {
                item.setMaximumRetailPrice(new BigDecimal("1499.00"));
                item.setMaximumRetailPriceCurrency("INR");
            }
        }

        AmazonProductListResponse response = new AmazonProductListResponse();
        response.setItems(page);
        response.setNumberOfResults(all.size());
        response.setMarketplaceId(properties.getMarketplaceId());
        response.setSellerId(StringUtils.hasText(properties.getSellerId())
                ? properties.getSellerId()
                : "DEMO-SELLER");
        response.setDemo(true);
        response.setSource(properties.hasLwaCredentials()
                ? "demo-mode-flag"
                : "demo-missing-lwa-client-credentials");
        return response;
    }

    private List<AmazonListedProductDto> demoItems() {
        List<AmazonListedProductDto> items = new ArrayList<>();
        items.add(demoItem(
                "AYPU021-3",
                "B0DEMOASIN01",
                "SPORTING_GOODS",
                "Li-Ning Demo Racket AYPU021-3",
                "LI-NING",
                List.of("BUYABLE", "DISCOVERABLE")));
        items.add(demoItem(
                "AYPW049-4",
                "B0DEMOASIN02",
                "SPORTING_GOODS",
                "Li-Ning Axforce 80 Demo - 4U",
                "LI-NING",
                List.of("BUYABLE", "DISCOVERABLE")));
        items.add(demoItem(
                "AYPT389-3",
                "B0DEMOASIN03",
                "SPORTING_GOODS",
                "Li-Ning Demo Shuttle / Accessory",
                "LI-NING",
                List.of("DISCOVERABLE")));
        items.add(demoItem(
                "SKU-DRAFT-001",
                null,
                "PRODUCT",
                "Draft listing (not buyable)",
                "PLAYPRO",
                List.of()));
        return items;
    }

    private AmazonListedProductDto demoItem(
            String sku,
            String asin,
            String productType,
            String name,
            String brand,
            List<String> statuses) {
        AmazonListedProductDto dto = new AmazonListedProductDto();
        dto.setSku(sku);
        dto.setAsin(asin);
        dto.setProductType(productType);
        dto.setConditionType("new_new");
        dto.setItemName(name);
        dto.setBrand(brand);
        dto.setStatusList(statuses);
        dto.setStatus(String.join(", ", statuses));
        dto.setMarketplaceId(properties.getMarketplaceId());
        dto.setCreatedDate("2026-01-01T00:00:00Z");
        dto.setLastUpdatedDate("2026-12-17T00:00:00Z");
        dto.setListingPrice(new BigDecimal("1299.00"));
        dto.setListingPriceCurrency("INR");
        dto.setMaximumRetailPrice(new BigDecimal("1499.00"));
        dto.setMaximumRetailPriceCurrency("INR");
        dto.setCompetitivePrice(new BigDecimal("1249.00"));
        dto.setCompetitivePriceCurrency("INR");
        dto.setCompetitiveSellerId(properties.getSellerId());
        dto.setCompetitiveBelongsToYou(true);
        dto.setCompetitiveSellerLabel(
                StringUtils.hasText(properties.getSellerId())
                        ? "you (" + properties.getSellerId() + ")"
                        : "you");
        return dto;
    }

    private static String textOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isTextual()) {
            return node.asText();
        }
        return null;
    }

    private static Integer asInt(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isNumber()) {
            return node.asInt();
        }
        return null;
    }
}
