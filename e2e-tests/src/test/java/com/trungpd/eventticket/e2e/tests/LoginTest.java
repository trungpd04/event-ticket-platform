package com.trungpd.eventticket.e2e.tests;

import com.trungpd.eventticket.e2e.config.BaseSeleniumTest;
import com.trungpd.eventticket.e2e.config.E2eConfig;
import com.trungpd.eventticket.e2e.pages.LoginPage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class LoginTest extends BaseSeleniumTest {

    @Test
    void emptyFormShowsRequiredFieldErrors() {
        LoginPage page = new LoginPage(driver, wait).open().submit();

        assertFalse(page.waitForEmailError().isBlank());
        assertFalse(page.waitForPasswordError().isBlank());
    }

    @Test
    void invalidCredentialsShowAuthenticationError() {
        LoginPage page = new LoginPage(driver, wait)
                .open()
                .login(E2eConfig.adminEmail(), "DefinitelyWrongPassword123!");

        assertFalse(page.waitForServerError().isBlank());
    }

    @Test
    void validAdminCredentialsStoreAccessToken() {
        LoginPage page = new LoginPage(driver, wait)
                .open()
                .login(E2eConfig.adminEmail(), E2eConfig.adminPassword());

        assertNotNull(page.waitForAccessToken());
    }
}

