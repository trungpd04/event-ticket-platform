package com.trungpd.eventticketplatform.operations.entity;

import com.trungpd.eventticketplatform.common.entity.BaseEntity;
import com.trungpd.eventticketplatform.operations.enums.CheckInResult;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.Builder;
import lombok.AllArgsConstructor;

@Entity
@Table(name = "checkin_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CheckInLog extends BaseEntity {

    @Column(name = "ticket_id")
    private Long ticketId;

    @Column(name = "event_id")
    private Long eventId;

    @Column(name = "checker_id", nullable = false)
    private Long checkerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "result", nullable = false, length = 32)
    private CheckInResult result;

    @Column(name = "detail", length = 512)
    private String detail;

    @Column(name = "ip_address", length = 64)
    private String ipAddress;

    @Column(name = "user_agent", length = 512)
    private String userAgent;
}
