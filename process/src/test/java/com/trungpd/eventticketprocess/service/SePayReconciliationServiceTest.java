package com.trungpd.eventticketprocess.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trungpd.eventticketprocess.support.WebhookConfigReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SePayReconciliationServiceTest {

    private WebhookConfigReader configReader;
    private SePayApiClient apiClient;
    private WebhookInboxQueueService queueService;
    private ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        configReader = mock(WebhookConfigReader.class);
        apiClient = mock(SePayApiClient.class);
        queueService = mock(WebhookInboxQueueService.class);
    }

    private SePayReconciliationService newService(String envToken) {
        SePayReconciliationService service = new SePayReconciliationService(
                configReader, apiClient, queueService, objectMapper, envToken);
        return spy(service);
    }

    private void stubEnabledAndDefaults() {
        when(configReader.getString(SePayReconciliationService.KEY_ENABLED, "false")).thenReturn("true");
        when(configReader.getString(eq(SePayReconciliationService.KEY_API_URL), anyString()))
                .thenReturn(SePayReconciliationService.DEFAULT_API_URL);
        when(configReader.getLong(eq(SePayReconciliationService.KEY_LOOKBACK_HOURS), anyLong())).thenReturn(24L);
    }

    @Test
    void reconcile_doesNothingWhenDisabled() {
        when(configReader.getString(SePayReconciliationService.KEY_ENABLED, "false")).thenReturn("false");
        SePayReconciliationService service = newService("ENV_TOKEN");

        SePayReconciliationService.ReconciliationSummary result = service.reconcileAt(LocalDateTime.now());

        assertThat(result.executed()).isFalse();
        assertThat(result.enqueuedCount()).isZero();
        verify(apiClient, never()).fetchTransactions(anyString(), anyString(), anyString(), anyString(), anyInt(), anyInt());
        verify(queueService, never()).enqueueIgnore(anyString(), anyString());
    }

    @Test
    void reconcile_doesNothingWhenEnabledButNoTokenAnywhere() {
        when(configReader.getString(SePayReconciliationService.KEY_ENABLED, "false")).thenReturn("true");
        when(configReader.getString(eq(SePayReconciliationService.KEY_API_TOKEN), any())).thenReturn(null);
        SePayReconciliationService service = newService("");

        SePayReconciliationService.ReconciliationSummary result = service.reconcileAt(LocalDateTime.now());

        assertThat(result.executed()).isFalse();
        verify(apiClient, never()).fetchTransactions(anyString(), anyString(), anyString(), anyString(), anyInt(), anyInt());
    }

    @Test
    void reconcile_usesEnvTokenFallbackAndCorrectTimeWindow() {
        stubEnabledAndDefaults();
        when(configReader.getString(eq(SePayReconciliationService.KEY_API_TOKEN), any())).thenAnswer(inv -> inv.getArgument(1));
        SePayReconciliationService service = newService("ENV_BEARER_TOKEN");
        doNothing().when(service).pauseBetweenPages();

        when(apiClient.fetchTransactions(anyString(), anyString(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new SePayApiClient.PageResult(List.of(), false));

        SePayReconciliationService.ReconciliationSummary result =
                service.reconcileAt(LocalDateTime.of(2027, 1, 1, 12, 0, 0));

        assertThat(result.executed()).isTrue();
        verify(apiClient).fetchTransactions(
                SePayReconciliationService.DEFAULT_API_URL,
                "ENV_BEARER_TOKEN",
                "2026-12-31 12:00:00",
                "2027-01-01 12:00:00",
                1, 100);
    }

    @Test
    void reconcile_enqueuesDeterministicWebhookPayloadAndCountsOnlyNew() throws Exception {
        stubEnabledAndDefaults();
        when(configReader.getString(eq(SePayReconciliationService.KEY_API_TOKEN), any())).thenReturn("TOKEN");
        SePayReconciliationService service = newService("");
        doNothing().when(service).pauseBetweenPages();

        SePayApiClient.SePayApiTransaction tx1 = new SePayApiClient.SePayApiTransaction(
                "uuid-1", 250000L, "in", "DHCODE1", "FT001", "Thanh toan DHCODE1");
        SePayApiClient.SePayApiTransaction tx2 = new SePayApiClient.SePayApiTransaction(
                "uuid-2", 120000L, "in", null, "FT002", "Khong co code");
        when(apiClient.fetchTransactions(anyString(), anyString(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new SePayApiClient.PageResult(List.of(tx1, tx2), false));
        when(queueService.enqueueIgnore(eq("API-uuid-1"), anyString())).thenReturn(true);
        when(queueService.enqueueIgnore(eq("API-uuid-2"), anyString())).thenReturn(false);

        SePayReconciliationService.ReconciliationSummary result =
                service.reconcileAt(LocalDateTime.of(2027, 1, 1, 10, 0, 0));

        assertThat(result.executed()).isTrue();
        assertThat(result.fetchedCount()).isEqualTo(2);
        assertThat(result.enqueuedCount()).isEqualTo(1);

        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(queueService).enqueueIgnore(eq("API-uuid-1"), payloadCaptor.capture());
        JsonNode payload = objectMapper.readTree(payloadCaptor.getValue());
        assertThat(payload.get("id").asText()).isEqualTo("API-uuid-1");
        assertThat(payload.get("transferType").asText()).isEqualTo("in");
        assertThat(payload.get("transferAmount").asLong()).isEqualTo(250000L);
        assertThat(payload.get("code").asText()).isEqualTo("DHCODE1");
        assertThat(payload.get("referenceCode").asText()).isEqualTo("FT001");
    }

    @Test
    void reconcile_skipsItemMissingIdButContinuesRestOfPage() {
        stubEnabledAndDefaults();
        when(configReader.getString(eq(SePayReconciliationService.KEY_API_TOKEN), any())).thenReturn("TOKEN");
        SePayReconciliationService service = newService("");
        doNothing().when(service).pauseBetweenPages();

        SePayApiClient.SePayApiTransaction invalid = new SePayApiClient.SePayApiTransaction(
                null, 1000L, "in", "X", null, null);
        SePayApiClient.SePayApiTransaction validA = new SePayApiClient.SePayApiTransaction(
                "u1", 10000L, "in", "A", "R1", null);
        SePayApiClient.SePayApiTransaction validB = new SePayApiClient.SePayApiTransaction(
                "u2", 20000L, "in", "B", "R2", null);
        when(apiClient.fetchTransactions(anyString(), anyString(), anyString(), anyString(), anyInt(), anyInt()))
                .thenReturn(new SePayApiClient.PageResult(List.of(invalid, validA, validB), false));
        when(queueService.enqueueIgnore(anyString(), anyString())).thenReturn(true);

        SePayReconciliationService.ReconciliationSummary result = service.reconcileAt(LocalDateTime.now());

        assertThat(result.fetchedCount()).isEqualTo(3);
        assertThat(result.enqueuedCount()).isEqualTo(2);
        verify(queueService, times(2)).enqueueIgnore(anyString(), anyString());
        verify(queueService).enqueueIgnore(eq("API-u1"), anyString());
        verify(queueService).enqueueIgnore(eq("API-u2"), anyString());
    }

    @Test
    void reconcile_readsAllPagesAndStopsWhenNoMorePages() {
        stubEnabledAndDefaults();
        when(configReader.getString(eq(SePayReconciliationService.KEY_API_TOKEN), any())).thenReturn("TOKEN");
        SePayReconciliationService service = newService("");
        doNothing().when(service).pauseBetweenPages();

        SePayApiClient.SePayApiTransaction tx1 = new SePayApiClient.SePayApiTransaction(
                "p1", 10000L, "in", "A", null, null);
        SePayApiClient.SePayApiTransaction tx2 = new SePayApiClient.SePayApiTransaction(
                "p2", 20000L, "in", "B", null, null);
        when(apiClient.fetchTransactions(anyString(), anyString(), anyString(), anyString(), eq(1), anyInt()))
                .thenReturn(new SePayApiClient.PageResult(List.of(tx1), true));
        when(apiClient.fetchTransactions(anyString(), anyString(), anyString(), anyString(), eq(2), anyInt()))
                .thenReturn(new SePayApiClient.PageResult(List.of(tx2), false));
        when(queueService.enqueueIgnore(anyString(), anyString())).thenReturn(true);

        SePayReconciliationService.ReconciliationSummary result = service.reconcileAt(LocalDateTime.now());

        assertThat(result.pagesFetched()).isEqualTo(2);
        assertThat(result.enqueuedCount()).isEqualTo(2);
        verify(service, times(1)).pauseBetweenPages();
        verify(apiClient).fetchTransactions(anyString(), anyString(), anyString(), anyString(), eq(2), anyInt());
        verify(apiClient, never()).fetchTransactions(anyString(), anyString(), anyString(), anyString(), eq(3), anyInt());
    }
}
