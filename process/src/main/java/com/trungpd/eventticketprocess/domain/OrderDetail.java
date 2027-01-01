package com.trungpd.eventticketprocess.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "order_details")
public class OrderDetail {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "order_id")
    private Long orderId;
    @Column(name = "ticket_type_id")
    private Long ticketTypeId;
    private Integer quantity;

    public Long getId() { return id; }
    public Long getOrderId() { return orderId; }
    public Integer getQuantity() { return quantity; }
}
