package com.playpro.amzseller.dto;

import java.util.ArrayList;
import java.util.List;

public class AmazonProductListResponse {

    private List<AmazonListedProductDto> items = new ArrayList<>();
    private Integer numberOfResults;
    private String nextToken;
    private String previousToken;
    private String marketplaceId;
    private String sellerId;
    private boolean demo;
    private String source;

    public List<AmazonListedProductDto> getItems() {
        return items;
    }

    public void setItems(List<AmazonListedProductDto> items) {
        this.items = items != null ? items : new ArrayList<>();
    }

    public Integer getNumberOfResults() {
        return numberOfResults;
    }

    public void setNumberOfResults(Integer numberOfResults) {
        this.numberOfResults = numberOfResults;
    }

    public String getNextToken() {
        return nextToken;
    }

    public void setNextToken(String nextToken) {
        this.nextToken = nextToken;
    }

    public String getPreviousToken() {
        return previousToken;
    }

    public void setPreviousToken(String previousToken) {
        this.previousToken = previousToken;
    }

    public String getMarketplaceId() {
        return marketplaceId;
    }

    public void setMarketplaceId(String marketplaceId) {
        this.marketplaceId = marketplaceId;
    }

    public String getSellerId() {
        return sellerId;
    }

    public void setSellerId(String sellerId) {
        this.sellerId = sellerId;
    }

    public boolean isDemo() {
        return demo;
    }

    public void setDemo(boolean demo) {
        this.demo = demo;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
