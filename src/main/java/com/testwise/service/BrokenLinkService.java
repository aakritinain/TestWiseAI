
package com.testwise.service;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

@Service
public class BrokenLinkService {

    public Map<String, Object> checkLinks(WebDriver driver) {

        List<WebElement> elements =
                driver.findElements(By.tagName("a"));

        Set<String> links = new LinkedHashSet<>();

        for (WebElement element : elements) {

            String link = element.getAttribute("href");

            if (link == null) {
                continue;
            }

            try {
                URI uri = URI.create(link);

     
String clean = link.split("#", 2)[0];
                if (ScanScope.sameOrigin(driver.getCurrentUrl(), clean) && ScanScope.allowed(clean)) {
                    links.add(clean);
                }

            } catch (IllegalArgumentException ignored) {
            }

            if (links.size() >= 20) {
                break;
            }
        }

        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        List<Map<String, Object>> results = new ArrayList<>();

        int working = 0;
        int broken = 0;
        int unverified = 0;

        for (String link : links) {

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("url", link);

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(link))
                        .timeout(Duration.ofSeconds(5))
                        .GET()
                        .build();

                HttpResponse<Void> response = client.send(
                        request,
                        HttpResponse.BodyHandlers.discarding()
                );

                int code = response.statusCode();

                item.put("statusCode", code);

                if (code >= 200 && code < 300) {
                    item.put("status", "WORKING");
                    working++;

                } else if (code == 404 || code == 410
                        || code >= 500) {
                    item.put("status", "BROKEN_OR_SERVER_ERROR");
                    broken++;

                } else {
                    item.put("status", "NEEDS_REVIEW");
                    unverified++;
                }

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                item.put("status", "INTERRUPTED");
                unverified++;
                results.add(item);
                break;

            } catch (Exception e) {
                item.put("status", "UNVERIFIED");
                unverified++;
            }

            results.add(item);
        }

        Map<String, Object> summary = new LinkedHashMap<>();

        summary.put("totalAnchorElements", elements.size());
        summary.put("checkedLinks", results.size());
        summary.put("workingLinks", working);
        summary.put("brokenLinks", broken);
        summary.put("unverifiedLinks", unverified);
        summary.put("linkDetails", results);

        return summary;
    }
}

