package com.trungpd.eventticketplatform.finance.payment;

import com.trungpd.eventticketplatform.finance.payment.sepay.SePayProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({PaymentProviderProperties.class, SePayProperties.class})
/**
 * Payment configuration for the API process. Background jobs (including webhook inbox
 * processing) are intentionally NOT scheduled here; they run in the standalone process module.
 */
public class PaymentConfig {
}
