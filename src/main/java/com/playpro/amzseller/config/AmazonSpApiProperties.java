package com.playpro.amzseller.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "amazon.spapi")
public class AmazonSpApiProperties {

    private boolean enabled = true;
    private boolean sandbox = true;
    private boolean demoMode = false;
    private String applicationId = "";
    private String clientId = "";
    private String clientSecret = "";
    private String refreshToken = "";
    private String lwaTokenUrl = "https://api.amazon.com/auth/o2/token";
    private String endpoint = "https://sandbox.sellingpartnerapi-eu.amazon.com";
    private String marketplaceId = "A21TJRUUN4KGV";
    private String sellerId = "";
    private String userAgent = "PlayProAmzSeller/1.0 (Language=Java)";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isSandbox() {
        return sandbox;
    }

    public void setSandbox(boolean sandbox) {
        this.sandbox = sandbox;
    }

    public boolean isDemoMode() {
        return demoMode;
    }

    public void setDemoMode(boolean demoMode) {
        this.demoMode = demoMode;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(String applicationId) {
        this.applicationId = applicationId;
    }

    public String getClientId() {
        return clientId;
    }

    public void setClientId(String clientId) {
        this.clientId = clientId;
    }

    public String getClientSecret() {
        return clientSecret;
    }

    public void setClientSecret(String clientSecret) {
        this.clientSecret = clientSecret;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getLwaTokenUrl() {
        return lwaTokenUrl;
    }

    public void setLwaTokenUrl(String lwaTokenUrl) {
        this.lwaTokenUrl = lwaTokenUrl;
    }

    public String getEndpoint() {
        return endpoint;
    }

    public void setEndpoint(String endpoint) {
        this.endpoint = endpoint;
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

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public boolean hasLwaCredentials() {
        return notBlank(clientId) && notBlank(clientSecret) && notBlank(refreshToken);
    }

    public boolean useDemoListings() {
        return demoMode || !hasLwaCredentials();
    }

    private static boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
