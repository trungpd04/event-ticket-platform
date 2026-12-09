package com.trungpd.eventticketplatform.identity.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.events.service.PlatformConfigService;
import com.trungpd.eventticketplatform.identity.entity.Otp;
import com.trungpd.eventticketplatform.identity.entity.OtpType;
import com.trungpd.eventticketplatform.identity.repository.OtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class OtpService implements IOtpService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String OPTION_SET_CODE = "OTP_CONFIG";
    private static final String EXPIRY_MINUTES_CODE = "EXPIRY_MINUTES";
    private static final String COOLDOWN_SECONDS_CODE = "COOLDOWN_SECONDS";
    private static final String MAX_REQUESTS_CODE = "MAX_REQUESTS";
    private static final String REQUEST_WINDOW_MINUTES_CODE = "REQUEST_WINDOW_MINUTES";
    private static final String MAX_FAILED_ATTEMPTS_CODE = "MAX_FAILED_ATTEMPTS";
    private static final String LOCK_MINUTES_CODE = "LOCK_MINUTES";

    private static final int DEFAULT_EXPIRY_MINUTES = 5;
    private static final int DEFAULT_COOLDOWN_SECONDS = 60;
    private static final int DEFAULT_MAX_REQUESTS = 5;
    private static final int DEFAULT_REQUEST_WINDOW_MINUTES = 15;
    private static final int DEFAULT_MAX_FAILED_ATTEMPTS = 5;
    private static final int DEFAULT_LOCK_MINUTES = 15;

    private final OtpRepository otpRepository;
    private final PlatformTransactionManager transactionManager;
    private final PlatformConfigService platformConfigService;

    @Transactional
    public String generateOtp(String email, OtpType type) {
        LocalDateTime now = LocalDateTime.now();
        int cooldownSeconds = configInt(COOLDOWN_SECONDS_CODE, DEFAULT_COOLDOWN_SECONDS);
        int maxRequests = configInt(MAX_REQUESTS_CODE, DEFAULT_MAX_REQUESTS);
        int requestWindowMinutes = configInt(REQUEST_WINDOW_MINUTES_CODE, DEFAULT_REQUEST_WINDOW_MINUTES);
        int expiryMinutes = configInt(EXPIRY_MINUTES_CODE, DEFAULT_EXPIRY_MINUTES);
        otpRepository.findTopByEmailIgnoreCaseAndTypeOrderByCreatedAtDesc(email, type)
                .filter(latest -> latest.getCreatedAt() != null
                        && latest.getCreatedAt().isAfter(now.minusSeconds(cooldownSeconds)))
                .ifPresent(latest -> {
                    throw new BusinessException("error.otp.rate-limited");
                });

        long recentRequests = otpRepository.countByEmailIgnoreCaseAndTypeAndCreatedAtAfter(
                email, type, now.minusMinutes(requestWindowMinutes));
        if (recentRequests >= maxRequests) {
            throw new BusinessException("error.otp.rate-limited");
        }

        String code = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));

        Otp otp = new Otp();
        otp.setEmail(email);
        otp.setCode(code);
        otp.setType(type);
        otp.setExpiredAt(now.plusMinutes(expiryMinutes));
        otp.setUsed(false);
        otp.setFailedAttempts(0);

        otpRepository.save(otp);
        return code;
    }

    public Otp validateOtp(String email, String code, OtpType type) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        ValidationResult result = template.execute(status -> validateAndRecordAttempt(email, code, type));
        if (result == null || result.errorCode() != null) {
            throw new BusinessException(result == null ? "error.otp.invalid" : result.errorCode());
        }
        return result.otp();
    }

    @Transactional
    public void markOtpAsUsed(Otp otp) {
        otp.setUsed(true);
        otpRepository.save(otp);
    }

    private boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }

    private ValidationResult validateAndRecordAttempt(String email, String code, OtpType type) {
        Otp otp = otpRepository.findTopByEmailIgnoreCaseAndTypeOrderByCreatedAtDesc(email, type)
                .orElse(null);
        if (otp == null) {
            return new ValidationResult(null, "error.otp.invalid");
        }

        LocalDateTime now = LocalDateTime.now();
        if (otp.getLockedUntil() != null && otp.getLockedUntil().isAfter(now)) {
            return new ValidationResult(null, "error.otp.too-many-attempts");
        }
        if (otp.isUsed()) {
            return new ValidationResult(null, "error.otp.used");
        }
        if (otp.getExpiredAt().isBefore(now)) {
            return new ValidationResult(null, "error.otp.expired");
        }
        if (constantTimeEquals(otp.getCode(), code)) {
            return new ValidationResult(otp, null);
        }

        int failedAttempts = otp.getFailedAttempts() + 1;
        int maxFailedAttempts = configInt(MAX_FAILED_ATTEMPTS_CODE, DEFAULT_MAX_FAILED_ATTEMPTS);
        otp.setFailedAttempts(failedAttempts);
        if (failedAttempts >= maxFailedAttempts) {
            int lockMinutes = configInt(LOCK_MINUTES_CODE, DEFAULT_LOCK_MINUTES);
            otp.setLockedUntil(now.plusMinutes(lockMinutes));
        }
        otpRepository.save(otp);
        return new ValidationResult(null, failedAttempts >= maxFailedAttempts
                ? "error.otp.too-many-attempts" : "error.otp.invalid");
    }

    private record ValidationResult(Otp otp, String errorCode) {}

    private int configInt(String valueCode, int defaultValue) {
        int configured = platformConfigService.getInt(OPTION_SET_CODE, valueCode, defaultValue);
        return configured > 0 ? configured : defaultValue;
    }

}
