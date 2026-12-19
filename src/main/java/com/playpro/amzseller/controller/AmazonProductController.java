package com.playpro.amzseller.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.playpro.amzseller.config.AmazonSpApiProperties;
import com.playpro.amzseller.dto.AmazonProductListResponse;
import com.playpro.amzseller.dto.UpdateListingPriceRequest;
import com.playpro.amzseller.dto.UpdateListingPriceResponse;
import com.playpro.amzseller.service.AmazonListingsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/amzseller")
public class AmazonProductController {

    private final AmazonListingsService listingsService;
    private final AmazonSpApiProperties properties;

    public AmazonProductController(AmazonListingsService listingsService, AmazonSpApiProperties properties) {
        this.listingsService = listingsService;
        this.properties = properties;
    }

    /**
     * List Amazon seller listings (SP-API searchListingsItems).
     */
    @GetMapping("/products")
    public AmazonProductListResponse listProducts(
            @RequestParam(required = false, defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String pageToken,
            @RequestParam(required = false) String sku,
            @RequestParam(required = false) String status) {
        return listingsService.listProducts(pageSize, pageToken, sku, status);
    }

    @GetMapping("/marketplaces")
    public JsonNode marketplaces() {
        return listingsService.marketplaceParticipations();
    }

    /**
     * Update Your Price for a seller SKU via Amazon patchListingsItem (purchasable_offer.our_price).
     */
    @PatchMapping("/products/{sku}/price")
    public UpdateListingPriceResponse updatePrice(
            @PathVariable("sku") String sku,
            @RequestBody UpdateListingPriceRequest request) {
        return listingsService.updateListingPrice(sku, request);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("enabled", properties.isEnabled());
        body.put("sandbox", properties.isSandbox());
        body.put("demoMode", properties.isDemoMode());
        body.put("usingDemoListings", properties.useDemoListings());
        body.put("hasLwaCredentials", properties.hasLwaCredentials());
        body.put("applicationIdConfigured", notBlank(properties.getApplicationId()));
        body.put("sellerIdConfigured", notBlank(properties.getSellerId()));
        body.put("marketplaceId", properties.getMarketplaceId());
        body.put("endpoint", properties.getEndpoint());
        return ResponseEntity.ok(body);
    }

    private static boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
