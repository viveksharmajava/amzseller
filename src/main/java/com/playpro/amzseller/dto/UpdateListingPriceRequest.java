package com.playpro.amzseller.dto;

import java.math.BigDecimal;

public class UpdateListingPriceRequest {

    private BigDecimal price;
    private String currency;
    private String productType;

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

    public String getProductType() {
        return productType;
    }

    public void setProductType(String productType) {
        this.productType = productType;
    }
}
