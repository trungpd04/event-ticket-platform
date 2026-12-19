package com.trungpd.eventticket.e2e.tests;

import com.trungpd.eventticket.e2e.config.BaseSeleniumTest;
import com.trungpd.eventticket.e2e.pages.RoutePage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PublicRouteSmokeTest extends BaseSeleniumTest {

    @ParameterizedTest(name = "public route {0} loads")
    @ValueSource(strings = {
            "/", "/events", "/login", "/register", "/forgot-password",
            "/check-mail", "/reset-password", "/code-verification"
    })
    void publicRoutesLoad(String path) {
        new RoutePage(driver, wait).open(path).assertLoaded(path);
    }
}

