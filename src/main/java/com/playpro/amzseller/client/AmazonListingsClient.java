package com.playpro.amzseller.client;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * Thin SP-API Listings Items client (searchListingsItems).
 * See https://developer-docs.amazon.com/sp-api/reference/searchlistingsitems
 */
@Component
public class AmazonListingsClient {

    private final SpApiHttpClient httpClient;

    public AmazonListingsClient(SpApiHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    public JsonNode searchListingsItems(
            String sellerId,
            String marketplaceId,
            int pageSize,
            String pageToken,
            String identifiers,
            String identifiersType,
            List<String> withStatus,
            String sortBy,
            String sortOrder) {

        UriComponentsBuilder builder = UriComponentsBuilder
                .fromHttpUrl(httpClient.endpointBase()
                        + "/listings/2021-08-01/items/" + encodePath(sellerId))
                .queryParam("marketplaceIds", marketplaceId)
                .queryParam("includedData", "summaries,attributes,issues,offers,fulfillmentAvailability,productTypes")
                .queryParam("pageSize", Math.min(Math.max(pageSize, 1), 20))
                .queryParam("sortBy", sortBy == null || sortBy.isBlank() ? "lastUpdatedDate" : sortBy)
                .queryParam("sortOrder", sortOrder == null || sortOrder.isBlank() ? "DESC" : sortOrder)
                .queryParam("issueLocale", "en_IN");

        if (pageToken != null && !pageToken.isBlank()) {
            builder.queryParam("pageToken", pageToken);
        }
        if (identifiers != null && !identifiers.isBlank()) {
            builder.queryParam("identifiers", identifiers);
            builder.queryParam("identifiersType",
                    identifiersType == null || identifiersType.isBlank() ? "SKU" : identifiersType);
        }
        if (withStatus != null) {
            for (String status : withStatus) {
                if (status != null && !status.isBlank()) {
                    builder.queryParam("withStatus", status.trim());
                }
            }
        }

        URI uri = builder.encode().build().toUri();
        return httpClient.get("searchListingsItems", uri);
    }

    public JsonNode getMarketplaceParticipations() {
        URI uri = URI.create(httpClient.endpointBase() + "/sellers/v1/marketplaceParticipations");
        return httpClient.get("getMarketplaceParticipations", uri);
    }

    /**
     * Partially update a listings item (e.g. purchasable_offer / our_price).
     * Docs: https://developer-docs.amazon.com/sp-api/reference/patchlistingsitem
     */
    public JsonNode patchListingsItem(
            String sellerId,
            String sku,
            String marketplaceId,
            Object patchBody) {
        URI uri = UriComponentsBuilder
                .fromHttpUrl(httpClient.endpointBase()
                        + "/listings/2021-08-01/items/"
                        + encodePath(sellerId) + "/" + encodePath(sku))
                .queryParam("marketplaceIds", marketplaceId)
                .queryParam("issueLocale", "en_IN")
                .encode()
                .build()
                .toUri();
        return httpClient.patch("patchListingsItem", uri, patchBody);
    }

    private static String encodePath(String value) {
        return UriComponentsBuilder.fromPath("/{id}")
                .buildAndExpand(value)
                .getPath()
                .substring(1);
    }
}
