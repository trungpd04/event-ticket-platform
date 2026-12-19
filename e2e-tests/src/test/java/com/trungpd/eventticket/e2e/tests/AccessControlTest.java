package com.trungpd.eventticket.e2e.tests;

import com.trungpd.eventticket.e2e.config.BaseSeleniumTest;
import com.trungpd.eventticket.e2e.config.E2eConfig;
import com.trungpd.eventticket.e2e.pages.RoutePage;
import com.trungpd.eventticket.e2e.support.ApiAuthenticator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class AccessControlTest extends BaseSeleniumTest {

    @Test
    void anonymousUserIsRedirectedFromAdmin() {
        new RoutePage(driver, wait).open("/admin/dashboard").assertRedirectedTo("/login");
    }

    @Test
    void anonymousUserIsRedirectedFromOrganizer() {
        new RoutePage(driver, wait).open("/organizer/events").assertRedirectedTo("/login");
    }

    @Test
    void anonymousUserIsRedirectedFromOrders() {
        new RoutePage(driver, wait).open("/my-orders").assertRedirectedTo("/login");
    }

    @Test
    void customerCannotOpenAdminArea() {
        Assumptions.assumeTrue(E2eConfig.customer().isConfigured(), "Configure customer credentials");
        new ApiAuthenticator(driver, wait).login(E2eConfig.customer());
        new RoutePage(driver, wait).open("/admin/dashboard").assertRedirectedTo("/");
    }

    @Test
    void adminCannotOpenOrganizerArea() {
        new ApiAuthenticator(driver, wait).login(E2eConfig.admin());
        new RoutePage(driver, wait).open("/organizer/events").assertRedirectedTo("/");
    }
}

