package com.trungpd.eventticketplatform.common.constant;

/**
 * Code cấu hình dùng chung. Không đặt business state hoặc message text tại đây.
 */
public final class Constants {

    public static final String ACTIVE = "ACTIVE";

    private Constants() {
        throw new UnsupportedOperationException("Constants class");
    }

    public static final class OptionSet {

        private OptionSet() {
            throw new UnsupportedOperationException("Constants class");
        }

        public static final class Reservation {
            public static final String CODE = "RESERVATION_CONFIG";
            public static final String MINUTES = "RESERVATION_MINUTES";
            public static final int DEFAULT_MINUTES = 5;

            private Reservation() {}
        }

        public static final class Payment {
            public static final String CONFIG_CODE = "PAYMENT_CONFIG";
            public static final String METHODS_CODE = "PAYMENT_METHODS";
            public static final String MAX_POLL_COUNT = "MAX_POLL_COUNT";
            public static final String POLL_FREQUENCY_MILLIS = "FREQUENCE_CALL_API_POLL";
            public static final int DEFAULT_MAX_POLL_COUNT = 300;
            public static final int DEFAULT_POLL_FREQUENCY_MILLIS = 3_000;

            private Payment() {}
        }

        public static final class Otp {
            public static final String CODE = "OTP_CONFIG";
            public static final String EXPIRY_MINUTES = "EXPIRY_MINUTES";
            public static final String COOLDOWN_SECONDS = "COOLDOWN_SECONDS";
            public static final String MAX_REQUESTS = "MAX_REQUESTS";
            public static final String REQUEST_WINDOW_MINUTES = "REQUEST_WINDOW_MINUTES";
            public static final String MAX_FAILED_ATTEMPTS = "MAX_FAILED_ATTEMPTS";
            public static final String LOCK_MINUTES = "LOCK_MINUTES";
            public static final int DEFAULT_EXPIRY_MINUTES = 5;
            public static final int DEFAULT_COOLDOWN_SECONDS = 60;
            public static final int DEFAULT_MAX_REQUESTS = 5;
            public static final int DEFAULT_REQUEST_WINDOW_MINUTES = 15;
            public static final int DEFAULT_MAX_FAILED_ATTEMPTS = 5;
            public static final int DEFAULT_LOCK_MINUTES = 15;

            private Otp() {}
        }

        public static final class Payout {
            public static final String CODE = "PAYOUT_CONFIG";
            public static final String HOLD_DAYS = "HOLD_DAYS";
            public static final int DEFAULT_HOLD_DAYS = 14;

            private Payout() {}
        }

        public static final class CheckIn {
            public static final String CODE = "CHECKIN_CONFIG";
            public static final String MAX_FAILURES_PER_MINUTE = "MAX_FAILURES_PER_MINUTE";
            public static final String HOLD_DAYS = "HOLD_DAYS";
            public static final int DEFAULT_HOLD_DAYS = 14;

            private CheckIn() {}
        }
    }
}
