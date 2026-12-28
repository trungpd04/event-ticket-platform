package com.trungpd.eventticketplatform.finance.payout.dto;

public record PayoutRevenueProjection(
        Long grossTicketAmount,
        Long discountAmount,
        Long commissionFee,
        Long orderCount
) {
}
