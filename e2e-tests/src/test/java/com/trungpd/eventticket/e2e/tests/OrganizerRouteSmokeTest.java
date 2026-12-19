package com.trungpd.eventticket.e2e.tests;

import com.trungpd.eventticket.e2e.config.BaseSeleniumTest;
import com.trungpd.eventticket.e2e.config.E2eConfig;
import com.trungpd.eventticket.e2e.pages.RoutePage;
import com.trungpd.eventticket.e2e.support.ApiAuthenticator;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class OrganizerRouteSmokeTest extends BaseSeleniumTest {

    @ParameterizedTest(name = "organizer route {0} loads")
    @ValueSource(strings = {
            "/organizer/events",
            "/organizer/events/create",
            "/organizer/finance",
            "/organizer/checkers"
    })
    void organizerRoutesLoad(String path) {
        Assumptions.assumeTrue(E2eConfig.organizer().isConfigured(),
                "Configure E2E_ORGANIZER_EMAIL and E2E_ORGANIZER_PASSWORD");
        new ApiAuthenticator(driver, wait).login(E2eConfig.organizer());
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }
}

