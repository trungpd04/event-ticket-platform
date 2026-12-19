package com.trungpd.eventticket.e2e.pages;

import com.trungpd.eventticket.e2e.config.E2eConfig;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

public final class RoutePage {

    private static final By PAGE_HEADING = By.cssSelector("h1, h2, h3");
    private final WebDriver driver;
    private final WebDriverWait wait;

    public RoutePage(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public RoutePage open(String path) {
        driver.get(E2eConfig.baseUrl() + path);
        wait.until(webDriver -> "complete".equals(
                ((JavascriptExecutor) webDriver).executeScript("return document.readyState")));
        return this;
    }

    public RoutePage assertLoaded(String expectedPath) {
        wait.until(ExpectedConditions.visibilityOfElementLocated(PAGE_HEADING));
        assertTrue(URIPath.matches(driver.getCurrentUrl(), expectedPath),
                () -> "Expected route " + expectedPath + " but was " + driver.getCurrentUrl());
        assertFalse(driver.findElement(By.tagName("body")).getText().isBlank(), "Page body must not be empty");
        return this;
    }

    public RoutePage assertRedirectedTo(String expectedPath) {
        wait.until(webDriver -> URIPath.matches(webDriver.getCurrentUrl(), expectedPath));
        return this;
    }

    private static final class URIPath {
        private static String from(String url) {
            String withoutProtocol = url.replaceFirst("^[a-zA-Z]+://[^/]+", "");
            int queryIndex = withoutProtocol.indexOf('?');
            return queryIndex >= 0 ? withoutProtocol.substring(0, queryIndex) : withoutProtocol;
        }

        private static boolean matches(String url, String expectedPath) {
            String actualPath = from(url);
            return "/".equals(expectedPath) ? "/".equals(actualPath) : actualPath.startsWith(expectedPath);
        }
    }
}

