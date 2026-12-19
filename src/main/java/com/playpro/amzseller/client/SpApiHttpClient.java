package com.playpro.amzseller.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.playpro.amzseller.config.AmazonSpApiProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.List;

/**
 * Shared SP-API HTTP caller with request/response logging for review.
 */
@Component
public class SpApiHttpClient {

    private static final Logger log = LoggerFactory.getLogger(SpApiHttpClient.class);

    private final RestTemplate restTemplate;
    private final LwaTokenClient lwaTokenClient;
    private final AmazonSpApiProperties properties;
    private final ObjectMapper objectMapper;

    public SpApiHttpClient(
            RestTemplate restTemplate,
            LwaTokenClient lwaTokenClient,
            AmazonSpApiProperties properties,
            ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.lwaTokenClient = lwaTokenClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public JsonNode get(String apiName, URI uri) {
        return exchange(apiName, HttpMethod.GET, uri, null);
    }

    public JsonNode patch(String apiName, URI uri, Object body) {
        return exchange(apiName, HttpMethod.PATCH, uri, body);
    }

    private JsonNode exchange(String apiName, HttpMethod method, URI uri, Object body) {
        String accessToken = lwaTokenClient.getAccessToken();
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        headers.set("x-amz-access-token", accessToken);
        headers.set(HttpHeaders.USER_AGENT, properties.getUserAgent());
        headers.setAccept(List.of(MediaType.APPLICATION_JSON));
        if (body != null) {
            headers.setContentType(MediaType.APPLICATION_JSON);
        }

        String requestBodyLog = "";
        try {
            if (body != null) {
                requestBodyLog = objectMapper.writeValueAsString(body);
            }
        } catch (Exception ignored) {
            requestBodyLog = String.valueOf(body);
        }

        log.info(
                "Amazon SP-API REQUEST [{}] {} {}{}",
                apiName,
                method.name(),
                uri,
                requestBodyLog.isBlank() ? "" : " body=" + truncate(requestBodyLog));

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    uri, method, new HttpEntity<>(body, headers), String.class);
            String responseBody = response.getBody() == null ? "{}" : response.getBody();
            log.info(
                    "Amazon SP-API RESPONSE [{}] status={} body={}",
                    apiName,
                    response.getStatusCodeValue(),
                    truncate(responseBody));
            return objectMapper.readTree(responseBody);
        } catch (RestClientResponseException ex) {
            String errBody = ex.getResponseBodyAsString();
            log.error(
                    "Amazon SP-API ERROR [{}] status={} body={}",
                    apiName,
                    ex.getRawStatusCode(),
                    truncate(errBody == null || errBody.isBlank() ? ex.getMessage() : errBody));
            throw new IllegalStateException(
                    "Amazon " + apiName + " error " + ex.getRawStatusCode() + ": "
                            + (errBody == null || errBody.isBlank() ? ex.getMessage() : errBody),
                    ex);
        } catch (Exception ex) {
            log.error("Amazon SP-API ERROR [{}] {}", apiName, ex.getMessage(), ex);
            throw new IllegalStateException("Amazon " + apiName + " call failed: " + ex.getMessage(), ex);
        }
    }

    public String endpointBase() {
        String endpoint = properties.getEndpoint();
        if (endpoint == null) {
            return "";
        }
        return endpoint.endsWith("/") ? endpoint.substring(0, endpoint.length() - 1) : endpoint;
    }

    private static String truncate(String body) {
        if (body == null) {
            return "";
        }
        int max = 8000;
        if (body.length() <= max) {
            return body;
        }
        return body.substring(0, max) + "...[truncated " + (body.length() - max) + " chars]";
    }
}
