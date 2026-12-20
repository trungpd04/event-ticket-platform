package com.trungpd.eventticketprocess.job;

import com.trungpd.eventticketprocess.lock.DatabaseJobLock;
import com.trungpd.eventticketprocess.repository.RefreshTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class RefreshTokenCleanupJob {
    private static final Logger log = LoggerFactory.getLogger(RefreshTokenCleanupJob.class);
    private final RefreshTokenRepository refreshTokenRepository;
    private final DatabaseJobLock jobLock;

    public RefreshTokenCleanupJob(RefreshTokenRepository refreshTokenRepository, DatabaseJobLock jobLock) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jobLock = jobLock;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "${app.scheduler.time-zone:Asia/Ho_Chi_Minh}")
    public void deleteExpiredTokens() {
        int count = jobLock.execute(1_004L,
                () -> refreshTokenRepository.deleteExpiredBefore(LocalDateTime.now().minusDays(30)), 0);
        if (count > 0) log.info("Deleted {} old refresh token(s)", count);
    }
}
