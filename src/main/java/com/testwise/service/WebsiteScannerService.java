
package com.testwise.service;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.logging.LoggingPreferences;
import org.openqa.selenium.logging.LogType;
import java.util.logging.Level;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class WebsiteScannerService {
    private final BrokenLinkService brokenLinkService;
    private final PageChecks checks;

public WebsiteScannerService(
        BrokenLinkService brokenLinkService, PageChecks checks) {
    this.checks = checks;

    this.brokenLinkService = brokenLinkService;
}

   public synchronized Map<String, Object> scanWebsite(String url) {

        Map<String, Object> result = new LinkedHashMap<>();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new", "--window-size=1440,900", "--disable-background-networking");
        LoggingPreferences logs = new LoggingPreferences();
        logs.enable(LogType.BROWSER, Level.ALL);
        options.setCapability("goog:loggingPrefs", logs);

        WebDriver driver = null;

        result.put("url", url);

        try {
            driver = new ChromeDriver(options);

            driver.manage().timeouts()
                  .pageLoadTimeout(Duration.ofSeconds(30));

            long startTime = System.currentTimeMillis();

            driver.get(url);

            long endTime = System.currentTimeMillis();

            if (!ScanScope.allowed(driver.getCurrentUrl()) || !ScanScope.sameOrigin(url,driver.getCurrentUrl())) throw new IllegalStateException("Navigation left approved origin");
            result.put("title", driver.getTitle());
            result.put("currentUrl", driver.getCurrentUrl());
            result.put("loadTimeMs", endTime - startTime);
            result.put("status", "LOADED");
            final WebDriver page = driver;
            run(result,"linkTesting",()->brokenLinkService.checkLinks(page));
            run(result,"imageTesting",()->checks.images(page));
            run(result,"javascriptErrors",()->checks.logs(page));
            run(result,"accessibilityReview",()->checks.accessibility(page));
            run(result,"formReview",()->checks.forms(page));
            run(result,"performance",()->checks.performance(page));
            run(result,"responsiveness",()->checks.responsive(page));
            run(result,"grammarReview",()->checks.grammar(page));
            run(result,"screenshot",()->((TakesScreenshot)page).getScreenshotAs(OutputType.BASE64));

        } catch (Exception e) {

            result.put("status", "ERROR");
            result.put("error", e.getMessage());

        } finally {

            if (driver != null) {
                try { driver.quit(); } catch (Exception ignored) {}
            }
        }

        return result;
    }
    @FunctionalInterface interface Check { Object get() throws Exception; }
    private void run(Map<String,Object> result,String name,Check check){
        try {result.put(name,check.get());} catch(Exception e){result.put(name,Map.of("status","UNVERIFIED","error",String.valueOf(e.getMessage())));}
    }
}

