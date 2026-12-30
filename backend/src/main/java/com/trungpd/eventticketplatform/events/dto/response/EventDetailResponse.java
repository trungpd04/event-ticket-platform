package com.trungpd.eventticketplatform.events.dto.response;

import com.trungpd.eventticketplatform.events.entity.EventStatus;
import com.fasterxml.jackson.annotation.JsonView;
import com.trungpd.eventticketplatform.common.response.ResponseViews;
import com.trungpd.eventticketplatform.ticketing.dto.response.TicketTypeResponse;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class EventDetailResponse {

    private Long id;
    private String title;
    private String description;
    private String location;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String thumbnailUrl;
    @JsonView(ResponseViews.Admin.class)
    private Long thumbnailFileId;
    private String bannerUrl;
    @JsonView(ResponseViews.Admin.class)
    private Long bannerFileId;
    private EventStatus status;
    private String rejectionReason;
    @JsonView(ResponseViews.Admin.class)
    private Long organizerId;
    @JsonView(ResponseViews.Admin.class)
    private Long feePolicyId;
    private WardResponse ward;
    @JsonView(ResponseViews.Admin.class)
    private Long wardId;
    private CategoryResponse category;
    private ProvinceResponse province;
    private LocalDateTime ticketSaleStartTime;
    private LocalDateTime ticketSaleEndTime;
    @JsonView(ResponseViews.Admin.class)
    private FeePolicySnapshotResponse feePolicySnapshot;
    private List<TicketTypeResponse> ticketTypes;
    @JsonView(ResponseViews.Admin.class)
    private List<PromotionResponse> activePromotions;
    @JsonView(ResponseViews.Admin.class)
    private EventSettingResponse settings;
    @JsonView(ResponseViews.Admin.class)
    private EventPayoutInfoResponse payoutInfo;

}
