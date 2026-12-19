package com.trungpd.eventticket.e2e.tests;

import com.trungpd.eventticket.e2e.config.BaseSeleniumTest;
import com.trungpd.eventticket.e2e.config.E2eConfig;
import com.trungpd.eventticket.e2e.pages.RoutePage;
import com.trungpd.eventticket.e2e.support.ApiAuthenticator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class CustomerRouteSmokeTest extends BaseSeleniumTest {

    @Test
    void myOrdersLoadsForCustomer() {
        requireCustomer();
        new ApiAuthenticator(driver, wait).login(E2eConfig.customer());
        new RoutePage(driver, wait).open("/my-orders").assertLoaded("/my-orders");
    }

    @Test
    void checkoutWithoutReservationReturnsToEvents() {
        requireCustomer();
        new ApiAuthenticator(driver, wait).login(E2eConfig.customer());
        new RoutePage(driver, wait).open("/checkout").assertRedirectedTo("/events");
    }

    private void requireCustomer() {
        Assumptions.assumeTrue(E2eConfig.customer().isConfigured(),
                "Configure E2E_CUSTOMER_EMAIL and E2E_CUSTOMER_PASSWORD");
    }
}

