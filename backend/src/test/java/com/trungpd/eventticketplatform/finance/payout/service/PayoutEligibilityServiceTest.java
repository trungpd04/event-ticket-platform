package com.trungpd.eventticketplatform.finance.payout.service;

import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.entity.EventPayoutInfo;
import com.trungpd.eventticketplatform.events.entity.EventStatus;
import com.trungpd.eventticketplatform.events.repository.EventPayoutInfoRepository;
import com.trungpd.eventticketplatform.events.service.PlatformConfigService;
import com.trungpd.eventticketplatform.finance.payout.repository.PayoutRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PayoutEligibilityServiceTest {

    @Mock private EventPayoutInfoRepository bankRepository;
    @Mock private PayoutRequestRepository payoutRepository;
    @Mock private PlatformConfigService configService;

    private PayoutEligibilityService service;

    @BeforeEach
    void setUp() {
        service = new PayoutEligibilityService(bankRepository, payoutRepository, configService);
        when(configService.getInt("PAYOUT_CONFIG", "HOLD_DAYS", 14)).thenReturn(14);
    }

    @Test
    void allowsClosedEventWhenHoldPeriodFromEventEndHasElapsed() {
        Event event = closedEvent(LocalDateTime.now().minusDays(15));
        when(bankRepository.findByEventId(1L)).thenReturn(Optional.of(validBank()));
        when(payoutRepository.existsByEventIdAndStatusIn(eq(1L), anyCollection())).thenReturn(false);

        PayoutEligibilityResult result = service.check(event, revenue());

        assertThat(result.allowed()).isTrue();
    }

    @Test
    void blocksClosedEventUntilHoldPeriodFromEventEndElapses() {
        Event event = closedEvent(LocalDateTime.now().minusDays(13));

        PayoutEligibilityResult result = service.check(event, revenue());

        assertThat(result.allowed()).isFalse();
        assertThat(result.reasonCode()).isEqualTo("error.payout.hold-period");
    }

    private Event closedEvent(LocalDateTime endTime) {
        Event event = new Event();
        event.setId(1L);
        event.setStatus(EventStatus.CLOSED);
        event.setEndTime(endTime);
        return event;
    }

    private EventPayoutInfo validBank() {
        EventPayoutInfo bank = new EventPayoutInfo();
        bank.setBankName("VCB");
        bank.setAccountNumber("0123456789");
        bank.setAccountHolder("NGUYEN VAN A");
        return bank;
    }

    private PayoutRevenue revenue() {
        return new PayoutRevenue(1, 100_000, 0, 100_000, 0, 10_000, 90_000);
    }
}
