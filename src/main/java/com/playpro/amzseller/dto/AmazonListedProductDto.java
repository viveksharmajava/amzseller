package com.playpro.amzseller.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class AmazonListedProductDto {

    private String sku;
    private String asin;
    private String productType;
    private String conditionType;
    private String status;
    private String itemName;
    private String brand;
    private String mainImageUrl;
    private List<String> statusList = new ArrayList<>();
    private String marketplaceId;
    private String createdDate;
    private String lastUpdatedDate;

    /** Your Amazon listing price from listings offers[].price (B2C). */
    private BigDecimal listingPrice;
    private String listingPriceCurrency;

    /** Maximum retail price (MRP) from purchasable_offer.maximum_retail_price (India). */
    private BigDecimal maximumRetailPrice;
    private String maximumRetailPriceCurrency;

    /** Competitive / Buy Box style price (getCompetitivePricing). */
    private BigDecimal competitivePrice;
    private String competitivePriceCurrency;
    private String competitiveSellerId;
    private String competitiveSellerLabel;
    private Boolean competitiveBelongsToYou;

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getAsin() {
        return asin;
    }

    public void setAsin(String asin) {
        this.asin = asin;
    }

    public String getProductType() {
        return productType;
    }

    public void setProductType(String productType) {
        this.productType = productType;
    }

    public String getConditionType() {
        return conditionType;
    }

    public void setConditionType(String conditionType) {
        this.conditionType = conditionType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getMainImageUrl() {
        return mainImageUrl;
    }

    public void setMainImageUrl(String mainImageUrl) {
        this.mainImageUrl = mainImageUrl;
    }

    public List<String> getStatusList() {
        return statusList;
    }

    public void setStatusList(List<String> statusList) {
        this.statusList = statusList != null ? statusList : new ArrayList<>();
    }

    public String getMarketplaceId() {
        return marketplaceId;
    }

    public void setMarketplaceId(String marketplaceId) {
        this.marketplaceId = marketplaceId;
    }

    public String getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(String createdDate) {
        this.createdDate = createdDate;
    }

    public String getLastUpdatedDate() {
        return lastUpdatedDate;
    }

    public void setLastUpdatedDate(String lastUpdatedDate) {
        this.lastUpdatedDate = lastUpdatedDate;
    }

    public BigDecimal getListingPrice() {
        return listingPrice;
    }

    public void setListingPrice(BigDecimal listingPrice) {
        this.listingPrice = listingPrice;
    }

    public String getListingPriceCurrency() {
        return listingPriceCurrency;
    }

    public void setListingPriceCurrency(String listingPriceCurrency) {
        this.listingPriceCurrency = listingPriceCurrency;
    }

    public BigDecimal getMaximumRetailPrice() {
        return maximumRetailPrice;
    }

    public void setMaximumRetailPrice(BigDecimal maximumRetailPrice) {
        this.maximumRetailPrice = maximumRetailPrice;
    }

    public String getMaximumRetailPriceCurrency() {
        return maximumRetailPriceCurrency;
    }

    public void setMaximumRetailPriceCurrency(String maximumRetailPriceCurrency) {
        this.maximumRetailPriceCurrency = maximumRetailPriceCurrency;
    }

    public BigDecimal getCompetitivePrice() {
        return competitivePrice;
    }

    public void setCompetitivePrice(BigDecimal competitivePrice) {
        this.competitivePrice = competitivePrice;
    }

    public String getCompetitivePriceCurrency() {
        return competitivePriceCurrency;
    }

    public void setCompetitivePriceCurrency(String competitivePriceCurrency) {
        this.competitivePriceCurrency = competitivePriceCurrency;
    }

    public String getCompetitiveSellerId() {
        return competitiveSellerId;
    }

    public void setCompetitiveSellerId(String competitiveSellerId) {
        this.competitiveSellerId = competitiveSellerId;
    }

    public String getCompetitiveSellerLabel() {
        return competitiveSellerLabel;
    }

    public void setCompetitiveSellerLabel(String competitiveSellerLabel) {
        this.competitiveSellerLabel = competitiveSellerLabel;
    }

    public Boolean getCompetitiveBelongsToYou() {
        return competitiveBelongsToYou;
    }

    public void setCompetitiveBelongsToYou(Boolean competitiveBelongsToYou) {
        this.competitiveBelongsToYou = competitiveBelongsToYou;
    }
}
