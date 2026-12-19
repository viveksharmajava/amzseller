package com.playpro.amzseller.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;

public class UpdateListingPriceResponse {

    private String sku;
    private BigDecimal price;
    private String currency;
    private String status;
    private String submissionId;
    private JsonNode amazonResponse;

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSubmissionId() {
        return submissionId;
    }

    public void setSubmissionId(String submissionId) {
        this.submissionId = submissionId;
    }

    public JsonNode getAmazonResponse() {
        return amazonResponse;
    }

    public void setAmazonResponse(JsonNode amazonResponse) {
        this.amazonResponse = amazonResponse;
    }
}
