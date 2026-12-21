package com.trungpd.eventticketprocess.repository;

import com.trungpd.eventticketprocess.domain.Event;
import com.trungpd.eventticketprocess.domain.EventStatus;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Event e SET e.status = com.trungpd.eventticketprocess.domain.EventStatus.ONGOING, e.updatedAt = CURRENT_TIMESTAMP WHERE e.status = com.trungpd.eventticketprocess.domain.EventStatus.PUBLISHED AND e.startTime <= CURRENT_TIMESTAMP")
    int startDueEvents();

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Event e SET e.status = com.trungpd.eventticketprocess.domain.EventStatus.CLOSED, e.updatedAt = CURRENT_TIMESTAMP WHERE e.status = com.trungpd.eventticketprocess.domain.EventStatus.ONGOING AND e.endTime <= CURRENT_TIMESTAMP")
    int closeFinishedEvents();

    List<Event> findByStatusAndTicketSaleStartTimeAfterOrderByTicketSaleStartTime(
            EventStatus status, LocalDateTime now);

    List<Event> findBySecretKeyIsNullAndStatusIn(Collection<EventStatus> statuses);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Event e SET e.secretKey = :secret, e.updatedAt = CURRENT_TIMESTAMP WHERE e.id = :id AND e.secretKey IS NULL AND e.status IN :statuses")
    int setSecretIfMissing(@Param("id") Long id, @Param("secret") String secret,
                           @Param("statuses") Collection<EventStatus> statuses);
}
