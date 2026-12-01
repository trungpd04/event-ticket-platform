package com.trungpd.eventticketplatform.identity.repository;

import com.trungpd.eventticketplatform.identity.entity.Otp;
import com.trungpd.eventticketplatform.identity.entity.OtpType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OtpRepository extends JpaRepository<Otp, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Otp> findTopByEmailIgnoreCaseAndTypeOrderByCreatedAtDesc(String email, OtpType type);

    long countByEmailIgnoreCaseAndTypeAndCreatedAtAfter(String email, OtpType type, LocalDateTime createdAfter);

}
