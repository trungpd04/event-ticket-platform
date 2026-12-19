package com.trungpd.eventticket.e2e.config;

public final class E2eConfig {

    private E2eConfig() {
    }

    public static String baseUrl() {
        return normalizeUrl(value("e2e.base-url", "E2E_BASE_URL", "http://localhost:3000"));
    }

    public static boolean headless() {
        return Boolean.parseBoolean(value("e2e.headless", "E2E_HEADLESS", "true"));
    }

    public static String adminEmail() {
        return value("e2e.admin-email", "E2E_ADMIN_EMAIL", "admin@example.com");
    }

    public static String adminPassword() {
        return value("e2e.admin-password", "E2E_ADMIN_PASSWORD", "Admin@123");
    }

    public static String apiUrl() {
        String configured = value("e2e.api-url", "E2E_API_URL", "");
        if (!configured.isBlank()) {
            return normalizeUrl(configured);
        }
        return baseUrl().contains("localhost:3000") ? "http://localhost:8081" : baseUrl();
    }

    public static Credentials admin() {
        return new Credentials(adminEmail(), adminPassword());
    }

    public static Credentials organizer() {
        return new Credentials(value("e2e.organizer-email", "E2E_ORGANIZER_EMAIL", ""),
                value("e2e.organizer-password", "E2E_ORGANIZER_PASSWORD", ""));
    }

    public static Credentials customer() {
        return new Credentials(value("e2e.customer-email", "E2E_CUSTOMER_EMAIL", ""),
                value("e2e.customer-password", "E2E_CUSTOMER_PASSWORD", ""));
    }

    public static String eventId() {
        return value("e2e.event-id", "E2E_EVENT_ID", "");
    }

    public static String orderId() {
        return value("e2e.order-id", "E2E_ORDER_ID", "");
    }

    public static String updateRequestId() {
        return value("e2e.update-request-id", "E2E_UPDATE_REQUEST_ID", "");
    }

    private static String value(String propertyName, String environmentName, String defaultValue) {
        String propertyValue = System.getProperty(propertyName);
        if (propertyValue != null && !propertyValue.isBlank()) {
            return propertyValue;
        }

        String environmentValue = System.getenv(environmentName);
        if (environmentValue != null && !environmentValue.isBlank()) {
            return environmentValue;
        }

        return defaultValue;
    }

    private static String normalizeUrl(String url) {
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    public static final class Credentials {
        private final String email;
        private final String password;

        Credentials(String email, String password) {
            this.email = email;
            this.password = password;
        }

        public String email() {
            return email;
        }

        public String password() {
            return password;
        }

        public boolean isConfigured() {
            return !email.isBlank() && !password.isBlank();
        }
    }
}


