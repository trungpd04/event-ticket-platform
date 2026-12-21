package com.trungpd.eventticketplatform.ticketing.service;

import com.trungpd.eventticketplatform.common.constant.Constants;
import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.common.exception.NotFoundException;
import com.trungpd.eventticketplatform.common.util.DataUtils;
import com.trungpd.eventticketplatform.common.util.LocaleUtils;
import com.trungpd.eventticketplatform.events.entity.Event;
import com.trungpd.eventticketplatform.events.entity.EventStatus;
import com.trungpd.eventticketplatform.events.entity.OptionSetValue;
import com.trungpd.eventticketplatform.events.repository.OptionSetValueRepository;
import com.trungpd.eventticketplatform.events.repository.EventRepository;
import com.trungpd.eventticketplatform.identity.entity.User;
import com.trungpd.eventticketplatform.identity.service.IUserService;
import com.trungpd.eventticketplatform.orders.entity.Order;
import com.trungpd.eventticketplatform.orders.entity.OrderDetail;
import com.trungpd.eventticketplatform.orders.enums.OrderStatus;
import com.trungpd.eventticketplatform.orders.repository.OrderDetailRepository;
import com.trungpd.eventticketplatform.orders.repository.OrderRepository;
import com.trungpd.eventticketplatform.orders.service.IOrderService;
import com.trungpd.eventticketplatform.ticketing.dto.request.ReserveTicketRequest;
import com.trungpd.eventticketplatform.ticketing.dto.request.ReservationItemRequest;
import com.trungpd.eventticketplatform.ticketing.dto.response.ReservationItemResponse;
import com.trungpd.eventticketplatform.ticketing.dto.response.ReserveTicketResponse;
import com.trungpd.eventticketplatform.ticketing.dto.response.TicketStatusResponse;
import com.trungpd.eventticketplatform.ticketing.entity.Ticket;
import com.trungpd.eventticketplatform.ticketing.entity.TicketType;
import com.trungpd.eventticketplatform.ticketing.repository.TicketPoolJdbcDao;
import com.trungpd.eventticketplatform.ticketing.repository.TicketRepository;
import com.trungpd.eventticketplatform.ticketing.repository.TicketTypeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class TicketService implements ITicketService {

    private final TicketRepository ticketRepository;
    private final TicketTypeRepository ticketTypeRepository;
    private final TicketPoolJdbcDao ticketPoolJdbcDao;
    private final EventRepository eventRepository;
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final IOrderService orderService;
    private final IUserService userService;
    private final OptionSetValueRepository optionSetValueRepository;

    @Value("${ticket.pool.batch-size:500}")
    private int poolBatchSize;

    @Value("${ticket.pool.warm-size:100}")
    private int poolWarmSize;

    @Transactional
    public void materializeWarmBatch(Long eventId) {
        List<TicketType> ticketTypes = ticketTypeRepository.findByEventId(eventId);
        if (ticketTypes.isEmpty()) {
            log.warn("No ticket types found for event {}. Skipping warm batch.", eventId);
            return;
        }

        for (TicketType ticketType : ticketTypes) {
            int total = ticketType.getTotalQuantity() == null ? 0 : ticketType.getTotalQuantity();
            if (total <= 0) {
                continue;
            }

            int warm = Math.min(total, poolWarmSize);
            ticketPoolJdbcDao.insertAvailableBatch(ticketType.getId(), eventId, warm);
            ticketTypeRepository.decrementAvailableQuantity(ticketType.getId(), warm);
            log.info("Materialized {}/{} warm tickets for ticket type {}", warm, total, ticketType.getId());
        }
    }

    @Transactional
    public void closeTicketSales(Long eventId) {
        List<Order> pendingOrders = orderRepository.findByEventIdAndStatus(eventId, OrderStatus.PENDING_PAYMENT);
        Map<Long, List<Long>> detailIdsByOrder = orderDetailRepository.findByOrderIdIn(
                        pendingOrders.stream().map(Order::getId).toList())
                .stream()
                .collect(Collectors.groupingBy(
                        OrderDetail::getOrderId,
                        Collectors.mapping(OrderDetail::getId, Collectors.toList())));
        int cancelledOrders = 0;
        int releasedTickets = 0;

        for (Order order : pendingOrders) {
            if (orderRepository.cancelPendingOrder(order.getId()) == 0) {
                continue;
            }
            List<Long> detailIds = detailIdsByOrder.getOrDefault(order.getId(), List.of());
            if (!detailIds.isEmpty()) {
                releasedTickets += ticketRepository.releaseTicketsByOrderDetailIds(detailIds);
            }
            cancelledOrders++;
        }

        log.info("Closed ticket sales for event {}: cancelled {} pending order(s), released {} ticket(s)",
                eventId, cancelledOrders, releasedTickets);
    }

    @Transactional
    public ReserveTicketResponse reserveTickets(Long userId, ReserveTicketRequest request) {
        User user = userService.findById(userId);
        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new NotFoundException("error.event.not-found"));

        validateEventForReservation(event);

        // A RESERVED ticket is never reclaimed directly. First transition its order to
        // EXPIRED and release the ticket atomically, then reservation may take it as AVAILABLE.
        orderService.expirePendingOrdersForEvent(event.getId());

        LocalDateTime now = LocalDateTime.now();
        int reservationMinutes = getReservationMinutes();
        LocalDateTime reservedUntil = now.plusMinutes(reservationMinutes);

        String orderCode = generateReservationCode();
        Order order = new Order();
        order.setCustomerId(user.getId());
        order.setEventId(event.getId());
        order.setOrderCode(orderCode);
        order.setLanguage(LocaleUtils.getLanguage());
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setExpiredAt(reservedUntil);
        order = orderRepository.save(order);

        List<OrderDetail> orderDetails = new ArrayList<>();
        List<ReservationItemResponse> itemResponses = new ArrayList<>();
        long totalAmount = 0;

        for (ReservationItemRequest item : request.getItems()) {
            TicketType ticketType = ticketTypeRepository.findById(item.getTicketTypeId())
                    .orElseThrow(() -> new NotFoundException("error.ticket-type.not-found"));

            if (!ticketType.getEventId().equals(event.getId())) {
                throw new BusinessException("error.ticket-type.not-in-event");
            }

            int quantity = item.getQuantity();
            int minPerOrder = ticketType.getMinPerOrder() == null ? 1 : ticketType.getMinPerOrder();
            int maxPerOrder = ticketType.getMaxPerOrder() == null
                    ? ticketType.getTotalQuantity()
                    : ticketType.getMaxPerOrder();
            if (quantity < minPerOrder || quantity > maxPerOrder) {
                throw new BusinessException("error.ticket-type.order-limit.invalid");
            }
            long subtotal = ticketType.getPrice() * quantity;

            OrderDetail detail = new OrderDetail();
            detail.setOrderId(order.getId());
            detail.setTicketTypeId(ticketType.getId());
            detail.setQuantity(quantity);
            detail.setUnitPrice(ticketType.getPrice());
            detail.setSubtotal(subtotal);
            orderDetails.add(detail);

            totalAmount += subtotal;
        }

        orderDetails = orderDetailRepository.saveAll(orderDetails);

        for (int i = 0; i < request.getItems().size(); i++) {
            ReservationItemRequest item = request.getItems().get(i);
            OrderDetail detail = orderDetails.get(i);
            TicketType ticketType = ticketTypeRepository.findById(item.getTicketTypeId()).orElseThrow();

            List<Ticket> reserved = ticketRepository.reserveTickets(
                    ticketType.getId(),
                    event.getId(),
                    item.getQuantity(),
                    reservedUntil,
                    detail.getId()
            );

            if (reserved.size() < item.getQuantity()) {
                reserved = refillAndReserve(
                        event.getId(), ticketType, item.getQuantity(), reserved, reservedUntil, detail.getId());
            }

            List<Long> ticketIds = reserved.stream()
                    .map(Ticket::getId)
                    .toList();

            itemResponses.add(ReservationItemResponse.builder()
                    .ticketTypeId(ticketType.getId())
                    .ticketTypeName(ticketType.getName())
                    .quantity(reserved.size())
                    .unitPrice(ticketType.getPrice())
                    .subtotal(ticketType.getPrice() * reserved.size())
                    .ticketIds(ticketIds)
                    .build());
        }

        order.setTotalTicketAmount(totalAmount);
        order.setFinalAmount(totalAmount);
        orderRepository.save(order);

        return ReserveTicketResponse.builder()
                .reservationId(orderCode)
                .reservedUntil(reservedUntil)
                .items(itemResponses)
                .totalAmount(totalAmount)
                .build();
    }

    private List<Ticket> refillAndReserve(Long eventId, TicketType ticketType, int quantity,
                                          List<Ticket> alreadyReserved, LocalDateTime reservedUntil,
                                          Long orderDetailId) {
        TicketType locked = ticketTypeRepository.findByIdForUpdate(ticketType.getId())
                .orElseThrow(() -> new NotFoundException("error.ticket-type.not-found"));

        int takeable = ticketRepository.countTakeable(ticketType.getId(), eventId);
        int shortfall = quantity - alreadyReserved.size() - takeable;

        if (shortfall > 0) {
            Integer available = locked.getAvailableQuantity();
            int refill = Math.min(poolBatchSize, available == null ? 0 : available);
            if (refill <= 0) {
                throw new BusinessException("error.ticket.not-enough",
                        new Object[]{ticketType.getName()});
            }
            ticketPoolJdbcDao.insertAvailableBatch(ticketType.getId(), eventId, refill);
            int decremented = ticketTypeRepository.decrementAvailableQuantity(ticketType.getId(), refill);
            if (decremented == 0) {
                throw new BusinessException("error.ticket.not-enough",
                        new Object[]{ticketType.getName()});
            }
            log.info("Refilled {} tickets for ticket type {} (ledger now {})",
                    refill, ticketType.getId(), available - refill);
        }

        int remaining = quantity - alreadyReserved.size();
        List<Ticket> more = ticketRepository.reserveTickets(
                ticketType.getId(), eventId, remaining, reservedUntil, orderDetailId);

        List<Ticket> all = new ArrayList<>(alreadyReserved);
        all.addAll(more);
        if (all.size() < quantity) {
            throw new BusinessException("error.ticket.not-enough",
                    new Object[]{ticketType.getName()});
        }
        return all;
    }

    @Transactional
    public void releaseTickets(Long userId, String reservationId) {
        User user = userService.findById(userId);
        Order order = orderRepository.findByOrderCode(reservationId)
                .orElseThrow(() -> new NotFoundException("error.order.not-found"));

        if (!order.getCustomerId().equals(user.getId())) {
            throw new BusinessException("error.order.not-owner");
        }

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new BusinessException("error.order.cannot-release");
        }

        if (orderRepository.cancelPendingOrder(order.getId()) == 0) {
            throw new BusinessException("error.order.cannot-release");
        }

        List<OrderDetail> details = orderDetailRepository.findByOrderId(order.getId());
        for (OrderDetail detail : details) {
            int released = ticketRepository.releaseTicketsByOrderDetailId(detail.getId());
            log.debug("Released {} tickets for order detail {}", released, detail.getId());
        }
    }

    @Transactional(readOnly = true)
    public TicketStatusResponse getTicketStatus(Long userId, Long ticketId) {
        User user = userService.findById(userId);
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("error.ticket.not-found"));

        if (ticket.getOrderDetailId() == null) {
            throw new BusinessException("error.ticket.not-owner");
        }
        OrderDetail detail = orderDetailRepository.findById(ticket.getOrderDetailId())
                .orElseThrow(() -> new NotFoundException("error.order.not-found"));
        Order order = orderRepository.findById(detail.getOrderId())
                .orElseThrow(() -> new NotFoundException("error.order.not-found"));
        if (!order.getCustomerId().equals(user.getId())) {
            throw new BusinessException("error.ticket.not-owner");
        }

        return TicketStatusResponse.builder()
                .ticketId(ticket.getId())
                .status(ticket.getStatus())
                .reservedUntil(ticket.getReservedUntil())
                .build();
    }

    private void validateEventForReservation(Event event) {
        if (event.getStatus() == EventStatus.ONGOING) {
            throw new BusinessException("error.event.already-started");
        }
        if (event.getStatus() != EventStatus.PUBLISHED) {
            throw new BusinessException("error.event.not-published");
        }

        LocalDateTime now = LocalDateTime.now();
        if (event.getTicketSaleStartTime() != null && now.isBefore(event.getTicketSaleStartTime())) {
            throw new BusinessException("error.event.sale-not-started");
        }
        if (event.getTicketSaleEndTime() != null && now.isAfter(event.getTicketSaleEndTime())) {
            throw new BusinessException("error.event.sale-ended");
        }
    }

    private int getReservationMinutes() {
        OptionSetValue setting = optionSetValueRepository
                .findByOptionSetCodeAndCode(
                        Constants.OptionSet.Reservation.CODE,
                        Constants.OptionSet.Reservation.MINUTES)
                .orElse(null);
        if (setting != null && !Constants.ACTIVE.equalsIgnoreCase(setting.getStatus())) {
            throw new BusinessException("error.reservation.minutes.config-invalid");
        }

        int minutes = DataUtils.configInt(
                setting == null ? null : setting.getValue(),
                Constants.OptionSet.Reservation.DEFAULT_MINUTES);
        if (minutes < 1) {
            throw new BusinessException("error.reservation.minutes.config-invalid");
        }
        return minutes;
    }

    private String generateReservationCode() {
        return "RES-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

}
