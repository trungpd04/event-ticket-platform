package com.trungpd.eventticketprocess.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SePayApiClientTest {

    private HttpClient httpClient;
    private SePayApiClient apiClient;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        httpClient = mock(HttpClient.class);
        apiClient = new SePayApiClient(httpClient, new ObjectMapper());
    }

    @Test
    void parsePage_mapsFieldsAndPaginationHasMoreFlag() {
        String json = """
                {
                  "status": "success",
                  "data": [
                    {
                      "id": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                      "transfer_type": "in",
                      "amount_in": 500000,
                      "code": "DHABC123",
                      "reference_number": "FT26069ABC",
                      "transaction_content": "Thanh toan DHABC123"
                    },
                    {
                      "id": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
                      "transfer_type": "in",
                      "amount_in": 100000,
                      "code": null,
                      "reference_number": null,
                      "transaction_content": "Chuyen khoan khong code"
                    }
                  ],
                  "meta": { "pagination": { "current_page": 1, "last_page": 3, "has_more": true } }
                }
                """;

        SePayApiClient.PageResult result = apiClient.parsePage(json);

        assertThat(result.hasMore()).isTrue();
        assertThat(result.items()).hasSize(2);
        assertThat(result.items().get(0).id()).isEqualTo("a1b2c3d4-e5f6-7890-abcd-ef1234567890");
        assertThat(result.items().get(0).amountIn()).isEqualTo(500000L);
        assertThat(result.items().get(0).code()).isEqualTo("DHABC123");
        assertThat(result.items().get(0).referenceNumber()).isEqualTo("FT26069ABC");
        assertThat(result.items().get(1).code()).isNull();
        assertThat(result.items().get(1).referenceNumber()).isNull();
    }

    @Test
    void parsePage_fallsBackToPageNumbersAndEmptyData() {
        SePayApiClient.PageResult more = apiClient.parsePage("""
                {"data":[],"meta":{"pagination":{"current_page":1,"last_page":2}}}
                """);
        assertThat(more.items()).isEmpty();
        assertThat(more.hasMore()).isTrue();

        SePayApiClient.PageResult last = apiClient.parsePage("""
                {"data":[],"meta":{"pagination":{"current_page":2,"last_page":2}}}
                """);
        assertThat(last.hasMore()).isFalse();

        SePayApiClient.PageResult empty = apiClient.parsePage("{\"data\":[]}");
        assertThat(empty.items()).isEmpty();
        assertThat(empty.hasMore()).isFalse();
    }

    @Test
    @SuppressWarnings("unchecked")
    void fetchTransactions_sendsBearerHeaderAndUrlEncodedParams() throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("{\"data\":[],\"meta\":{\"pagination\":{\"has_more\":false}}}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        apiClient.fetchTransactions("https://userapi.sepay.vn/v2/transactions", "my-secret-token",
                "2027-01-01 00:00:00", "2027-01-01 23:59:59", 1, 100);

        ArgumentCaptor<HttpRequest> captor = ArgumentCaptor.forClass(HttpRequest.class);
        org.mockito.Mockito.verify(httpClient).send(captor.capture(), any(HttpResponse.BodyHandler.class));
        HttpRequest sent = captor.getValue();
        assertThat(sent.headers().firstValue("Authorization")).contains("Bearer my-secret-token");
        String query = sent.uri().getRawQuery();
        assertThat(query)
                .contains("transfer_type=in")
                .contains("transaction_date_from=2027-01-01%2000%3A00%3A00")
                .contains("transaction_date_to=2027-01-01%2023%3A59%3A59")
                .contains("per_page=100&page=1");
    }

    @Test
    @SuppressWarnings("unchecked")
    void fetchTransactions_throwsOnNon2xxStatus() throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(429);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        assertThatThrownBy(() -> apiClient.fetchTransactions("https://userapi.sepay.vn/v2/transactions",
                "token", "2027-01-01 00:00:00", "2027-01-01 23:59:59", 1, 100))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("429");
    }

    @Test
    @SuppressWarnings("unchecked")
    void fetchTransactions_throwsOnMalformedJson() throws Exception {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(200);
        when(response.body()).thenReturn("not-json{");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        assertThatThrownBy(() -> apiClient.fetchTransactions("https://userapi.sepay.vn/v2/transactions",
                "token", "2027-01-01 00:00:00", "2027-01-01 23:59:59", 1, 100))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Invalid SePay API response JSON");
    }
}
