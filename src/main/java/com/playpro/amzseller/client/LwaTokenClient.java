package com.playpro.amzseller.client;

import com.playpro.amzseller.config.AmazonSpApiProperties;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Component
public class LwaTokenClient {

    private final RestTemplate restTemplate;
    private final AmazonSpApiProperties properties;
    private final AtomicReference<CachedToken> cache = new AtomicReference<>();

    public LwaTokenClient(RestTemplate restTemplate, AmazonSpApiProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    public synchronized String getAccessToken() {
        CachedToken current = cache.get();
        if (current != null && Instant.now().isBefore(current.expiresAt.minusSeconds(60))) {
            return current.accessToken;
        }

        if (!properties.hasLwaCredentials()) {
            throw new IllegalStateException(
                    "Amazon LWA credentials incomplete. Set amazon.spapi.client-id, "
                            + "amazon.spapi.client-secret, and amazon.spapi.refresh-token "
                            + "(client id/secret are not in amazon.txt — get them from the "
                            + "Solution Provider Portal / Seller Central LWA credentials).");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", properties.getRefreshToken().trim());
        form.add("client_id", properties.getClientId().trim());
        form.add("client_secret", properties.getClientSecret().trim());

        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                    properties.getLwaTokenUrl(),
                    new HttpEntity<>(form, headers),
                    Map.class);
            Map<?, ?> body = response.getBody();
            if (body == null || body.get("access_token") == null) {
                throw new IllegalStateException("LWA token response missing access_token");
            }
            String accessToken = String.valueOf(body.get("access_token"));
            int expiresIn = 3600;
            Object expiresObj = body.get("expires_in");
            if (expiresObj instanceof Number) {
                expiresIn = ((Number) expiresObj).intValue();
            }
            cache.set(new CachedToken(accessToken, Instant.now().plusSeconds(expiresIn)));
            return accessToken;
        } catch (RestClientException ex) {
            throw new IllegalStateException("Failed to exchange LWA refresh token: " + ex.getMessage(), ex);
        }
    }

    private static final class CachedToken {
        private final String accessToken;
        private final Instant expiresAt;

        private CachedToken(String accessToken, Instant expiresAt) {
            this.accessToken = accessToken;
            this.expiresAt = expiresAt;
        }
    }
}
