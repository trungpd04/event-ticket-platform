package com.trungpd.eventticketprocess.job;

import com.trungpd.eventticketprocess.domain.Order;
import com.trungpd.eventticketprocess.domain.OrderDetail;
import com.trungpd.eventticketprocess.lock.DatabaseJobLock;
import com.trungpd.eventticketprocess.repository.OrderDetailRepository;
import com.trungpd.eventticketprocess.repository.OrderRepository;
import com.trungpd.eventticketprocess.repository.PromotionRepository;
import com.trungpd.eventticketprocess.repository.TicketRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OrderExpirationJob {
    private static final Logger log = LoggerFactory.getLogger(OrderExpirationJob.class);
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final TicketRepository ticketRepository;
    private final PromotionRepository promotionRepository;
    private final DatabaseJobLock jobLock;

    public OrderExpirationJob(OrderRepository orderRepository, OrderDetailRepository orderDetailRepository,
                              TicketRepository ticketRepository, PromotionRepository promotionRepository,
                              DatabaseJobLock jobLock) {
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.ticketRepository = ticketRepository;
        this.promotionRepository = promotionRepository;
        this.jobLock = jobLock;
    }

    @Scheduled(fixedDelayString = "${app.jobs.order-expiration.delay-ms:60000}")
    public void expireOrders() {
        int count = jobLock.execute(1_001L, this::expirePendingOrders, 0);
        if (count > 0) log.info("Expired {} pending order(s) and released their reserved tickets", count);
    }

    private int expirePendingOrders() {
        int expired = 0;
        for (Long orderId : orderRepository.findExpiredPendingIds()) {
            if (orderRepository.expireIfPending(orderId) == 0) continue;
            Order order = orderRepository.findById(orderId).orElseThrow();
            List<Long> detailIds = orderDetailRepository.findByOrderId(orderId).stream()
                    .map(OrderDetail::getId).toList();
            if (!detailIds.isEmpty()) ticketRepository.releaseReservedByOrderDetailIds(detailIds);
            if (order.getPromotionId() != null) promotionRepository.decrementUsedCount(order.getPromotionId());
            expired++;
        }
        return expired;
    }
}
