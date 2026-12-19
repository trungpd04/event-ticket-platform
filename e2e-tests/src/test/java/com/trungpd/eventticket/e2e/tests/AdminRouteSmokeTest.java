package com.trungpd.eventticket.e2e.tests;

import com.trungpd.eventticket.e2e.config.BaseSeleniumTest;
import com.trungpd.eventticket.e2e.config.E2eConfig;
import com.trungpd.eventticket.e2e.pages.RoutePage;
import com.trungpd.eventticket.e2e.support.ApiAuthenticator;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AdminRouteSmokeTest extends BaseSeleniumTest {

    @ParameterizedTest(name = "admin route {0} loads")
    @ValueSource(strings = {
            "/admin/dashboard",
            "/admin/events/approval",
            "/admin/event-update-requests",
            "/admin/categories",
            "/admin/fee-policies",
            "/admin/payouts"
    })
    void adminRoutesLoad(String path) {
        new ApiAuthenticator(driver, wait).login(E2eConfig.admin());
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }
}

