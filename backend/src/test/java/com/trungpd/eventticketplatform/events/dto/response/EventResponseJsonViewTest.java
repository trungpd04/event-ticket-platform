package com.trungpd.eventticketplatform.events.dto.response;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.trungpd.eventticketplatform.common.response.ResponseViews;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventResponseJsonViewTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void publicEventDetailDoesNotExposeInternalOrFinancialFields() throws Exception {
        EventDetailResponse response = EventDetailResponse.builder()
                .id(10L)
                .title("Public event")
                .organizerId(20L)
                .thumbnailFileId(30L)
                .bannerFileId(40L)
                .feePolicyId(50L)
                .wardId(60L)
                .feePolicySnapshot(FeePolicySnapshotResponse.builder()
                        .organizerCommissionRate(new BigDecimal("0.10"))
                        .customerFeeRate(new BigDecimal("0.03"))
                        .customerFlatFee(5000L)
                        .build())
                .activePromotions(List.of(PromotionResponse.builder().code("SECRET20").build()))
                .settings(EventSettingResponse.builder().isPublic(true).build())
                .payoutInfo(EventPayoutInfoResponse.builder()
                        .bankName("Private bank")
                        .accountNumber("0123456789")
                        .accountHolder("PRIVATE HOLDER")
                        .build())
                .build();

        JsonNode json = serialize(response, ResponseViews.Public.class);

        assertTrue(json.has("id"));
        assertTrue(json.has("title"));
        assertFalse(json.has("organizerId"));
        assertFalse(json.has("thumbnailFileId"));
        assertFalse(json.has("bannerFileId"));
        assertFalse(json.has("feePolicyId"));
        assertFalse(json.has("wardId"));
        assertFalse(json.has("feePolicySnapshot"));
        assertFalse(json.has("activePromotions"));
        assertFalse(json.has("settings"));
        assertFalse(json.has("payoutInfo"));
    }

    @Test
    void adminEventDetailRetainsInternalFields() throws Exception {
        EventDetailResponse response = EventDetailResponse.builder()
                .id(10L)
                .organizerId(20L)
                .thumbnailFileId(30L)
                .bannerFileId(40L)
                .feePolicyId(50L)
                .wardId(60L)
                .activePromotions(List.of(PromotionResponse.builder().code("SECRET20").build()))
                .settings(EventSettingResponse.builder().isPublic(true).build())
                .payoutInfo(EventPayoutInfoResponse.builder().accountNumber("0123456789").build())
                .build();

        JsonNode json = serialize(response, ResponseViews.Admin.class);

        assertTrue(json.has("organizerId"));
        assertTrue(json.has("thumbnailFileId"));
        assertTrue(json.has("bannerFileId"));
        assertTrue(json.has("feePolicyId"));
        assertTrue(json.has("wardId"));
        assertTrue(json.has("activePromotions"));
        assertTrue(json.has("settings"));
        assertTrue(json.has("payoutInfo"));
    }

    @Test
    void publicEventListItemDoesNotExposePayoutOrInternalIds() throws Exception {
        EventResponse response = EventResponse.builder()
                .id(10L)
                .title("Public event")
                .organizerId(20L)
                .thumbnailFileId(30L)
                .bannerFileId(40L)
                .payoutInfo(EventPayoutInfoResponse.builder().accountNumber("0123456789").build())
                .build();

        JsonNode json = serialize(response, ResponseViews.Public.class);

        assertTrue(json.has("id"));
        assertTrue(json.has("title"));
        assertFalse(json.has("organizerId"));
        assertFalse(json.has("thumbnailFileId"));
        assertFalse(json.has("bannerFileId"));
        assertFalse(json.has("payoutInfo"));
    }

    private JsonNode serialize(Object value, Class<?> view) throws Exception {
        String json = objectMapper.writerWithView(view).writeValueAsString(value);
        return objectMapper.readTree(json);
    }
}
