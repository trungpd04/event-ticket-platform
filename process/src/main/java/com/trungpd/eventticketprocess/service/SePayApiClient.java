package com.trungpd.eventticketprocess.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Thin HTTP client for SePay API v2 (transaction list endpoint).
 * <p>
 * Uses JDK HttpClient (connect timeout 10s, request timeout 30s) with Bearer token auth.
 * Callers are responsible for pacing requests to respect SePay's 3 req/s rate limit.
 */
@Component
public class SePayApiClient {

    public record SePayApiTransaction(
            String id,
            long amountIn,
            String transferType,
            String code,
            String referenceNumber,
            String content) {}

    public record PageResult(List<SePayApiTransaction> items, boolean hasMore) {}

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;

    public SePayApiClient(ObjectMapper objectMapper) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(), objectMapper);
    }

    public SePayApiClient(HttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Fetches a single page of incoming bank transactions within [dateFrom, dateTo] (format yyyy-MM-dd HH:mm:ss).
     * Non-2xx responses, network I/O errors or malformed JSON throw IllegalStateException.
     */
    public PageResult fetchTransactions(String apiUrl, String token, String dateFrom, String dateTo,
                                        int page, int perPage) {
        String separator = apiUrl.contains("?") ? "&" : "?";
        String url = apiUrl + separator
                + "transfer_type=in"
                + "&transaction_date_sort=asc"
                + "&transaction_date_from=" + encode(dateFrom)
                + "&transaction_date_to=" + encode(dateTo)
                + "&per_page=" + perPage
                + "&page=" + page;

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + token)
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while calling SePay API", e);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to call SePay API: " + e.getMessage(), e);
        }

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException("SePay API returned HTTP " + response.statusCode());
        }
        return parsePage(response.body());
    }

    PageResult parsePage(String body) {
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode data = root != null ? root.get("data") : null;
            List<SePayApiTransaction> items = new ArrayList<>();
            if (data != null && data.isArray()) {
                for (JsonNode node : data) {
                    items.add(new SePayApiTransaction(
                            textOrNull(node.get("id")),
                            node.path("amount_in").asLong(0L),
                            textOrNull(node.get("transfer_type")),
                            textOrNull(node.get("code")),
                            textOrNull(node.get("reference_number")),
                            textOrNull(node.get("transaction_content"))));
                }
            }

            boolean hasMore = false;
            JsonNode pagination = root != null ? root.path("meta").path("pagination") : null;
            if (pagination != null && !pagination.isMissingNode()) {
                JsonNode hasMoreNode = pagination.get("has_more");
                if (hasMoreNode != null && hasMoreNode.isBoolean()) {
                    hasMore = hasMoreNode.asBoolean();
                } else if (pagination.hasNonNull("current_page") && pagination.hasNonNull("last_page")) {
                    hasMore = pagination.get("current_page").asInt() < pagination.get("last_page").asInt();
                }
            }
            return new PageResult(items, hasMore);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid SePay API response JSON: " + e.getMessage(), e);
        }
    }

    private String textOrNull(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        String value = node.asText();
        return value == null || value.isBlank() ? null : value;
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
