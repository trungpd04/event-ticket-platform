package com.trungpd.eventticket.e2e.support;

import com.trungpd.eventticket.e2e.config.E2eConfig;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.json.Json;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

public final class ApiAuthenticator {

    private final WebDriver driver;
    private final WebDriverWait wait;

    public ApiAuthenticator(WebDriver driver, WebDriverWait wait) {
        this.driver = driver;
        this.wait = wait;
    }

    public void login(E2eConfig.Credentials credentials) {
        String token = requestAccessToken(credentials);
        driver.get(E2eConfig.baseUrl() + "/login");
        wait.until(documentReady());
        ((JavascriptExecutor) driver).executeScript(
                "window.localStorage.setItem('serviceToken', arguments[0]);", token);
    }

    private String requestAccessToken(E2eConfig.Credentials credentials) {
        String body = "{\"email\":\"" + jsonEscape(credentials.email())
                + "\",\"password\":\"" + jsonEscape(credentials.password()) + "\"}";
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(E2eConfig.apiUrl() + "/api/v1/auth/login"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json")
                .header("Accept-Language", "vi-VN")
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .build();

        try {
            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200) {
                throw new IllegalStateException("API login failed with HTTP " + response.statusCode());
            }
            return extractToken(response.body());
        } catch (IOException e) {
            throw new IllegalStateException("Cannot connect to login API at " + E2eConfig.apiUrl(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("API login was interrupted", e);
        }
    }

    @SuppressWarnings("unchecked")
    private String extractToken(String responseBody) {
        Map<String, Object> root = new Json().toType(responseBody, Map.class);
        Object payload = root.get("data");
        Map<String, Object> data = payload instanceof Map ? (Map<String, Object>) payload : root;
        Object accessToken = data.get("accessToken");
        if (!(accessToken instanceof String) || ((String) accessToken).isBlank()) {
            throw new IllegalStateException("Login response did not contain accessToken");
        }
        return (String) accessToken;
    }

    private String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private ExpectedCondition<Boolean> documentReady() {
        return webDriver -> "complete".equals(
                ((JavascriptExecutor) webDriver).executeScript("return document.readyState"));
    }
}

