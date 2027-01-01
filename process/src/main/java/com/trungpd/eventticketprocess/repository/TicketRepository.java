package com.trungpd.eventticketprocess.repository;

import com.trungpd.eventticketprocess.domain.Ticket;
import com.trungpd.eventticketprocess.domain.TicketStatus;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Ticket t SET t.status = com.trungpd.eventticketprocess.domain.TicketStatus.AVAILABLE, t.reservedUntil = NULL, t.orderDetailId = NULL, t.updatedAt = CURRENT_TIMESTAMP WHERE t.orderDetailId IN :ids AND t.status = com.trungpd.eventticketprocess.domain.TicketStatus.RESERVED")
    int releaseReservedByOrderDetailIds(@Param("ids") Collection<Long> ids);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Ticket t SET t.status = com.trungpd.eventticketprocess.domain.TicketStatus.PAID, t.reservedUntil = NULL, t.updatedAt = CURRENT_TIMESTAMP WHERE t.orderDetailId IN :ids AND t.status = com.trungpd.eventticketprocess.domain.TicketStatus.RESERVED")
    int markPaidByOrderDetailIds(@Param("ids") Collection<Long> ids);

    List<Ticket> findByOrderDetailIdIn(Collection<Long> orderDetailIds);

    @Query("SELECT t FROM Ticket t WHERE t.status = :status AND (t.qrCode IS NULL OR t.qrCode NOT LIKE :prefix)")
    List<Ticket> findLegacyQrTickets(@Param("status") TicketStatus status, @Param("prefix") String prefix);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Ticket t SET t.qrCode = :qr, t.updatedAt = CURRENT_TIMESTAMP WHERE t.id = :id AND t.status = com.trungpd.eventticketprocess.domain.TicketStatus.PAID AND (t.qrCode IS NULL OR t.qrCode NOT LIKE :prefix)")
    int updateQrIfStillPaidAndLegacy(@Param("id") Long id, @Param("qr") String qr,
                                     @Param("prefix") String prefix);
}
