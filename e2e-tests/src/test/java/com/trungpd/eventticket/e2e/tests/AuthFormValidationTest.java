package com.trungpd.eventticket.e2e.tests;

import com.trungpd.eventticket.e2e.config.BaseSeleniumTest;
import com.trungpd.eventticket.e2e.config.E2eConfig;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;

import static org.junit.jupiter.api.Assertions.assertFalse;

class AuthFormValidationTest extends BaseSeleniumTest {

    @Test
    void registrationRejectsEmptyRequiredFields() {
        driver.get(E2eConfig.baseUrl() + "/register");
        wait.until(ExpectedConditions.elementToBeClickable(By.cssSelector("button[type='submit']"))).click();

        assertVisibleError("firstname-signup-helper-text");
        assertVisibleError("lastname-signup-helper-text");
        assertVisibleError("email-signup-helper-text");
        assertVisibleError("password-signup-helper-text");
    }

    @Test
    void forgotPasswordRejectsInvalidEmail() {
        driver.get(E2eConfig.baseUrl() + "/forgot-password");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email-forgot"))).sendKeys("not-an-email");
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        assertVisibleError("email-forgot-helper-text");
    }

    private void assertVisibleError(String id) {
        String error = wait.until(ExpectedConditions.visibilityOfElementLocated(By.id(id))).getText();
        assertFalse(error.isBlank());
    }
}
