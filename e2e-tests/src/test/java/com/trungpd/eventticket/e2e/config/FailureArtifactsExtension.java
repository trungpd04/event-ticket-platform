package com.trungpd.eventticket.e2e.config;

import org.junit.jupiter.api.extension.AfterTestExecutionCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.function.Supplier;

final class FailureArtifactsExtension implements AfterTestExecutionCallback {

    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
    private final Supplier<WebDriver> driverSupplier;

    FailureArtifactsExtension(Supplier<WebDriver> driverSupplier) {
        this.driverSupplier = driverSupplier;
    }

    @Override
    public void afterTestExecution(ExtensionContext context) {
        if (context.getExecutionException().isEmpty()) {
            return;
        }

        WebDriver driver = driverSupplier.get();
        if (driver == null) {
            return;
        }

        String safeName = context.getRequiredTestClass().getSimpleName()
                + "-" + context.getRequiredTestMethod().getName()
                + "-" + TIMESTAMP.format(LocalDateTime.now());
        Path outputDirectory = Path.of("target", "selenium-artifacts", safeName);

        try {
            Files.createDirectories(outputDirectory);
            Files.writeString(outputDirectory.resolve("page-source.html"), driver.getPageSource(), StandardCharsets.UTF_8);
            Files.writeString(outputDirectory.resolve("current-url.txt"), driver.getCurrentUrl(), StandardCharsets.UTF_8);

            if (driver instanceof TakesScreenshot) {
                Path screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE).toPath();
                Files.copy(screenshot, outputDirectory.resolve("screenshot.png"), StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException | RuntimeException artifactError) {
            System.err.println("Could not save Selenium failure artifacts: " + artifactError.getMessage());
        }
    }
}

