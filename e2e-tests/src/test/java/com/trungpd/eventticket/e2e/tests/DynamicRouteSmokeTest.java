package com.trungpd.eventticket.e2e.tests;

import com.trungpd.eventticket.e2e.config.BaseSeleniumTest;
import com.trungpd.eventticket.e2e.config.E2eConfig;
import com.trungpd.eventticket.e2e.pages.RoutePage;
import com.trungpd.eventticket.e2e.support.ApiAuthenticator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

class DynamicRouteSmokeTest extends BaseSeleniumTest {

    @Test
    void publicEventDetailLoads() {
        Assumptions.assumeFalse(E2eConfig.eventId().isBlank(), "Configure E2E_EVENT_ID");
        String path = "/events/" + E2eConfig.eventId();
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }

    @Test
    void organizerEventDetailLoads() {
        requireOrganizerEvent();
        new ApiAuthenticator(driver, wait).login(E2eConfig.organizer());
        String path = "/organizer/events/" + E2eConfig.eventId();
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }

    @Test
    void organizerEventEditLoads() {
        requireOrganizerEvent();
        new ApiAuthenticator(driver, wait).login(E2eConfig.organizer());
        String path = "/organizer/events/" + E2eConfig.eventId() + "/edit";
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }

    @Test
    void organizerEventCheckerAssignmentLoads() {
        requireOrganizerEvent();
        new ApiAuthenticator(driver, wait).login(E2eConfig.organizer());
        String path = "/organizer/events/" + E2eConfig.eventId() + "/checkers";
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }

    @Test
    void customerOrderDetailLoads() {
        Assumptions.assumeTrue(E2eConfig.customer().isConfigured(), "Configure customer credentials");
        Assumptions.assumeFalse(E2eConfig.orderId().isBlank(), "Configure E2E_ORDER_ID");
        new ApiAuthenticator(driver, wait).login(E2eConfig.customer());
        String path = "/my-orders/" + E2eConfig.orderId();
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }

    @Test
    void paymentSuccessPageLoads() {
        Assumptions.assumeTrue(E2eConfig.customer().isConfigured(), "Configure customer credentials");
        Assumptions.assumeFalse(E2eConfig.orderId().isBlank(), "Configure E2E_ORDER_ID");
        new ApiAuthenticator(driver, wait).login(E2eConfig.customer());
        String path = "/payment/success";
        new RoutePage(driver, wait)
                .open(path + "?orderId=" + E2eConfig.orderId())
                .assertLoaded(path);
    }

    @Test
    void adminEventApprovalDetailLoads() {
        Assumptions.assumeFalse(E2eConfig.eventId().isBlank(), "Configure E2E_EVENT_ID");
        new ApiAuthenticator(driver, wait).login(E2eConfig.admin());
        String path = "/admin/events/approval/" + E2eConfig.eventId();
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }

    @Test
    void adminUpdateRequestDetailLoads() {
        Assumptions.assumeFalse(E2eConfig.updateRequestId().isBlank(), "Configure E2E_UPDATE_REQUEST_ID");
        new ApiAuthenticator(driver, wait).login(E2eConfig.admin());
        String path = "/admin/event-update-requests/" + E2eConfig.updateRequestId();
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }

    private void requireOrganizerEvent() {
        Assumptions.assumeTrue(E2eConfig.organizer().isConfigured(), "Configure organizer credentials");
        Assumptions.assumeFalse(E2eConfig.eventId().isBlank(), "Configure E2E_EVENT_ID");
    }
}

