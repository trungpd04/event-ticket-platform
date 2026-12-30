package com.trungpd.eventticketplatform.events.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.trungpd.eventticketplatform.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "events")
@Getter
@Setter
@NoArgsConstructor
public class Event extends BaseEntity {

    @Column(name = "organizer_id", nullable = false)
    private Long organizerId;

    @Column(name = "fee_policy_id", nullable = false)
    private Long feePolicyId;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "location")
    private String location;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @Column(name = "cover_image_url", length = 500)
    private String coverImageUrl;

    @Column(name = "category_id")
    private Long categoryId;

    @Column(name = "province_id")
    private Long provinceId;

    @Column(name = "ward_id")
    private Long wardId;

    @Column(name = "ticket_sale_start_time")
    private LocalDateTime ticketSaleStartTime;

    @Column(name = "ticket_sale_end_time")
    private LocalDateTime ticketSaleEndTime;

    @Column(name = "organizer_commission_rate_snapshot", precision = 5, scale = 4)
    private BigDecimal organizerCommissionRateSnapshot;

    @Column(name = "customer_fee_rate_snapshot", precision = 5, scale = 4)
    private BigDecimal customerFeeRateSnapshot;

    @Column(name = "customer_flat_fee_snapshot")
    private Long customerFlatFeeSnapshot;

    @JsonIgnore
    @Column(name = "secret_key", length = 64)
    private String secretKey;

    @Column(name = "rejection_reason", length = 1000)
    private String rejectionReason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private EventStatus status;

}
