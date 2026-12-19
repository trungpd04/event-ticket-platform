package com.trungpd.eventticket.e2e.pages;

import com.trungpd.eventticket.e2e.config.E2eConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public final class LoginPage {

    private static final By EMAIL = By.cssSelector("[data-testid='login-email']");
    private static final By PASSWORD = By.cssSelector("[data-testid='login-password']");
    private static final By SUBMIT = By.cssSelector("[data-testid='login-submit']");
    private static final By SERVER_ERROR = By.cssSelector("[data-testid='login-error']");
    private static final By EMAIL_ERROR = By.id("email-login-helper-text");
    private static final By PASSWORD_ERROR = By.id("password-login-helper-text");

    private final WebDriver driver;
    private final WebDriverWait wait;

    public LoginPage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public LoginPage open() {
        driver.get(E2eConfig.baseUrl() + "/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL));
        return this;
    }

    public LoginPage login(String email, String password) {
        WebElement emailInput = wait.until(ExpectedConditions.elementToBeClickable(EMAIL));
        emailInput.clear();
        emailInput.sendKeys(email);

        WebElement passwordInput = driver.findElement(PASSWORD);
        passwordInput.clear();
        passwordInput.sendKeys(password);
        submit();
        return this;
    }

    public LoginPage submit() {
        wait.until(ExpectedConditions.elementToBeClickable(SUBMIT)).click();
        return this;
    }

    public String waitForServerError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(SERVER_ERROR)).getText();
    }

    public String waitForEmailError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(EMAIL_ERROR)).getText();
    }

    public String waitForPasswordError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(PASSWORD_ERROR)).getText();
    }

    public String waitForAccessToken() {
        return wait.until(webDriver -> {
            Object token = ((JavascriptExecutor) webDriver)
                    .executeScript("return window.localStorage.getItem('serviceToken');");
            return token instanceof String && !((String) token).isBlank() ? (String) token : null;
        });
    }
}

