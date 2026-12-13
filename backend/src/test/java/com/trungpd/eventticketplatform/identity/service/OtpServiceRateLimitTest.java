package com.trungpd.eventticketplatform.identity.service;

import com.trungpd.eventticketplatform.common.exception.BusinessException;
import com.trungpd.eventticketplatform.identity.entity.Otp;
import com.trungpd.eventticketplatform.identity.entity.OtpType;
import com.trungpd.eventticketplatform.identity.repository.OtpRepository;
import com.trungpd.eventticketplatform.events.service.PlatformConfigService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OtpServiceRateLimitTest {

    @Mock private OtpRepository otpRepository;
    @Mock private PlatformTransactionManager transactionManager;
    @Mock private PlatformConfigService platformConfigService;
    private OtpService otpService;

    @BeforeEach
    void setUp() {
        otpService = new OtpService(otpRepository, transactionManager, platformConfigService);
        when(platformConfigService.getInt(any(), any(), any(Integer.class)))
                .thenAnswer(invocation -> invocation.getArgument(2));
    }

    @Test
    void generateOtp_recentRequest_shouldBeRateLimited() {
        Otp latest = otp("123456");
        latest.setCreatedAt(LocalDateTime.now().minusSeconds(10));
        when(otpRepository.findTopByEmailIgnoreCaseAndTypeOrderByCreatedAtDesc(
                "user@example.com", OtpType.FORGOT_PASSWORD)).thenReturn(Optional.of(latest));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> otpService.generateOtp("user@example.com", OtpType.FORGOT_PASSWORD));

        assertEquals("error.otp.rate-limited", exception.getMessageKey());
        verify(otpRepository, never()).markAllUnusedByEmailAsUsed(any());
    }

    @Test
    void generateOtp_shouldCreateSecureSixDigitCode() {
        when(otpRepository.findTopByEmailIgnoreCaseAndTypeOrderByCreatedAtDesc(
                "user@example.com", OtpType.FORGOT_PASSWORD)).thenReturn(Optional.empty());
        when(otpRepository.countByEmailIgnoreCaseAndTypeAndCreatedAtAfter(
                any(), any(), any())).thenReturn(0L);
        when(otpRepository.save(any(Otp.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String code = otpService.generateOtp("user@example.com", OtpType.FORGOT_PASSWORD);

        assertTrue(code.matches("\\d{6}"));
        verify(otpRepository).markAllUnusedByEmailAsUsed("user@example.com");
    }

    @Test
    void fifthInvalidAttempt_shouldPersistMaxAttemptsBeforeReturningError() {
        Otp otp = otp("123456");
        otp.setFailedAttempts(4);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(otpRepository.findTopByEmailIgnoreCaseAndTypeOrderByCreatedAtDesc(
                "user@example.com", OtpType.FORGOT_PASSWORD)).thenReturn(Optional.of(otp));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> otpService.validateOtp("user@example.com", "000000", OtpType.FORGOT_PASSWORD));

        assertEquals("error.otp.too-many-attempts", exception.getMessageKey());
        ArgumentCaptor<Otp> captor = ArgumentCaptor.forClass(Otp.class);
        verify(otpRepository).save(captor.capture());
        assertEquals(5, captor.getValue().getFailedAttempts());
        verify(transactionManager).commit(any());
    }

    @Test
    void attemptAfterMaximum_shouldBeRejectedWithoutIncrementingAgain() {
        Otp otp = otp("123456");
        otp.setFailedAttempts(5);
        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(otpRepository.findTopByEmailIgnoreCaseAndTypeOrderByCreatedAtDesc(
                "user@example.com", OtpType.FORGOT_PASSWORD)).thenReturn(Optional.of(otp));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> otpService.validateOtp("user@example.com", "123456", OtpType.FORGOT_PASSWORD));

        assertEquals("error.otp.too-many-attempts", exception.getMessageKey());
        verify(otpRepository, never()).save(any());
        verify(transactionManager).commit(any());
    }

    private Otp otp(String code) {
        Otp otp = new Otp();
        otp.setCode(code);
        otp.setType(OtpType.FORGOT_PASSWORD);
        otp.setExpiredAt(LocalDateTime.now().plusMinutes(5));
        return otp;
    }
}
