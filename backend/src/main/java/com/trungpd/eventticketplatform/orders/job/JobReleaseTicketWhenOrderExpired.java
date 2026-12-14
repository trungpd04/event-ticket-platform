package com.trungpd.eventticketplatform.orders.job;

import com.trungpd.eventticketplatform.orders.service.IOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class JobReleaseTicketWhenOrderExpired {

    private final IOrderService orderService;

    @Scheduled(fixedRate = 60000)
    public void expirePendingOrders() {
        orderService.expirePendingOrders(LocalDateTime.now());
    }
}
