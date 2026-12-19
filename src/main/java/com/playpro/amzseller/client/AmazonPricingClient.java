package com.playpro.amzseller.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Product Pricing API v0 — getCompetitivePricing.
 * Amazon expects Asins/Skus as a single comma-delimited query value (not repeated params).
 * Docs: https://developer-docs.amazon.com/sp-api/reference/getcompetitivepricing
 */
@Component
public class AmazonPricingClient {

    private final SpApiHttpClient httpClient;

    public AmazonPricingClient(SpApiHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public JsonNode getCompetitivePricingByAsins(String marketplaceId, Collection<String> asins) {
        List<String> cleaned = cleanIds(asins);
        if (cleaned.isEmpty()) {
            return null;
        }
        // Batch in chunks of 20
        List<JsonNode> payloads = new ArrayList<>();
        for (int i = 0; i < cleaned.size(); i += 20) {
            List<String> chunk = cleaned.subList(i, Math.min(i + 20, cleaned.size()));
            URI uri = UriComponentsBuilder
                    .fromHttpUrl(httpClient.endpointBase() + "/products/pricing/v0/competitivePrice")
                    .queryParam("MarketplaceId", marketplaceId)
                    .queryParam("ItemType", "Asin")
                    .queryParam("CustomerType", "Consumer")
                    .queryParam("Asins", String.join(",", chunk))
                    .encode()
                    .build()
                    .toUri();
            payloads.add(httpClient.get("getCompetitivePricing", uri));
        }
        return mergePayloads(payloads);
    }

    public JsonNode getCompetitivePricingBySkus(String marketplaceId, Collection<String> skus) {
        List<String> cleaned = cleanIds(skus);
        if (cleaned.isEmpty()) {
            return null;
        }
        List<JsonNode> payloads = new ArrayList<>();
        for (int i = 0; i < cleaned.size(); i += 20) {
            List<String> chunk = cleaned.subList(i, Math.min(i + 20, cleaned.size()));
            URI uri = UriComponentsBuilder
                    .fromHttpUrl(httpClient.endpointBase() + "/products/pricing/v0/competitivePrice")
                    .queryParam("MarketplaceId", marketplaceId)
                    .queryParam("ItemType", "Sku")
                    .queryParam("CustomerType", "Consumer")
                    .queryParam("Skus", String.join(",", chunk))
                    .encode()
                    .build()
                    .toUri();
            payloads.add(httpClient.get("getCompetitivePricing", uri));
        }
        return mergePayloads(payloads);
    }

    private JsonNode mergePayloads(List<JsonNode> roots) {
        if (roots == null || roots.isEmpty()) {
            return null;
        }
        if (roots.size() == 1) {
            return roots.get(0);
        }
        com.fasterxml.jackson.databind.node.ObjectNode merged =
                com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.objectNode();
        com.fasterxml.jackson.databind.node.ArrayNode payload =
                com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
        for (JsonNode root : roots) {
            if (root == null) {
                continue;
            }
            JsonNode p = root.path("payload");
            if (p.isArray()) {
                p.forEach(payload::add);
            }
        }
        merged.set("payload", payload);
        return merged;
    }

    private static List<String> cleanIds(Collection<String> ids) {
        if (ids == null) {
            return List.of();
        }
        return ids.stream()
                .filter(StringUtils::hasText)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
    }
}
