
package com.testwise.controller;

import com.testwise.service.WebsiteScannerService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.Map;
import com.testwise.service.ScanScope;

@RestController
@RequestMapping("/api/scan")
public class WebsiteScannerController {

    private final WebsiteScannerService scannerService;
    private final com.testwise.repository.WebsiteScanRepository history;
    private final com.fasterxml.jackson.databind.ObjectMapper mapper;

    public WebsiteScannerController(
            WebsiteScannerService scannerService, com.testwise.repository.WebsiteScanRepository history, com.fasterxml.jackson.databind.ObjectMapper mapper) {
        this.scannerService = scannerService; this.history = history; this.mapper = mapper;
    }

    @GetMapping("/history")
    public java.util.List<Map<String,Object>> history() {
      return history.findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC,"id")).stream().map(x -> Map.<String,Object>of("id",x.id,"url",x.url,"title",x.title,"status",x.status,"scannedAt",x.scannedAt,"loadTimeMs",x.loadTimeMs,"findingCount",x.findingCount)).toList();
    }
    @GetMapping("/history/{id}")
    public com.fasterxml.jackson.databind.JsonNode report(@PathVariable Long id) throws com.fasterxml.jackson.core.JsonProcessingException {
      return mapper.readTree(history.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND)).report);
    }
    @PostMapping("/website")
    public Map<String, Object> scanWebsite(
            @RequestBody Map<String, String> request) {

        String url = request.getOrDefault("url", "").trim();

        if (!"true".equals(request.get("authorized")) || !ScanScope.allowed(url)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Website is not approved for testing."
            );
        }

        Map<String,Object> result = scannerService.scanWebsite(url);
        java.util.List<Map<String,Object>> findings = new java.util.ArrayList<>();
        Object links = result.get("linkTesting");
        if (links instanceof Map<?,?> m && m.get("linkDetails") instanceof java.util.List<?> rows) for(Object row:rows) if(row instanceof Map<?,?> x && "BROKEN_OR_SERVER_ERROR".equals(x.get("status"))) findings.add(Map.of("severity","MEDIUM","issue","Link HTTP "+x.get("statusCode"),"evidence",x));
        for(String key: java.util.List.of("imageTesting","javascriptErrors","responsiveness","grammarReview","accessibilityReview")) if(result.get(key) instanceof java.util.List<?> rows) for(Object row:rows) {
          if(key.equals("imageTesting") && (!(row instanceof Map<?,?> x) || !"BROKEN".equals(x.get("status")))) continue;
          if(key.equals("responsiveness") && (!(row instanceof Map<?,?> x) || !Boolean.TRUE.equals(x.get("overflow")))) continue;
          findings.add(Map.of("severity",key.equals("grammarReview")||key.equals("accessibilityReview")?"LOW":"MEDIUM","issue",key,"evidence",row));
        }
        result.put("findings",findings);
        com.testwise.model.WebsiteScan scan = new com.testwise.model.WebsiteScan();
        scan.url=url; scan.title=String.valueOf(result.getOrDefault("title","")); scan.status=String.valueOf(result.get("status")); scan.scannedAt=java.time.Instant.now(); scan.findingCount=findings.size();
        if(result.get("loadTimeMs") instanceof Number n) scan.loadTimeMs=n.longValue();
        try { scan.report=mapper.writeValueAsString(result); history.save(scan); result.put("scanId",scan.id); }
        catch(Exception e){result.put("historyWarning","Scan completed but history could not be saved.");}
        return result;
    }
}


