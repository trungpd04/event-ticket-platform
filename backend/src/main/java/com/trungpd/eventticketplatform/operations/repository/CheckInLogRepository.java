package com.trungpd.eventticketplatform.operations.repository;

import com.trungpd.eventticketplatform.operations.entity.CheckInLog;
import com.trungpd.eventticketplatform.operations.enums.CheckInResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Optional;

@Repository
public interface CheckInLogRepository extends JpaRepository<CheckInLog, Long> {

    long countByCheckerIdAndResultInAndCreatedAtAfter(
            Long checkerId, Collection<CheckInResult> results, LocalDateTime after);

    long countByEventIdAndResultIn(Long eventId, Collection<CheckInResult> results);

    Optional<CheckInLog> findFirstByTicketIdAndResultOrderByCreatedAtAsc(Long ticketId, CheckInResult result);

    Page<CheckInLog> findByEventId(Long eventId, Pageable pageable);

    Page<CheckInLog> findByEventIdAndResult(Long eventId, CheckInResult result, Pageable pageable);

    @Query("SELECT l FROM CheckInLog l WHERE l.eventId = :eventId AND l.result IN :results")
    Page<CheckInLog> findByEventIdAndResultIn(
            @Param("eventId") Long eventId,
            @Param("results") Collection<CheckInResult> results,
            Pageable pageable);
}
