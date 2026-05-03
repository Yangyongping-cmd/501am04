package com.smartagriculture.controller;

import com.smartagriculture.model.Alert;
import com.smartagriculture.service.AlertPushService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AlertController {
    
    private final AlertPushService alertPushService;
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @GetMapping("/latest")
    public ResponseEntity<List<Alert>> getLatestAlerts(
            @RequestParam(defaultValue = "20") int count) {
        return ResponseEntity.ok(alertPushService.getLatestAlerts(count));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<Alert> getAlertById(@PathVariable Long id) {
        Optional<Alert> alert = alertPushService.getAlertById(id);
        return alert.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
    
    @GetMapping("/level/{level}")
    public ResponseEntity<List<Alert>> getByLevel(@PathVariable String level) {
        return ResponseEntity.ok(alertPushService.getAlertsByLevel(level.toUpperCase()));
    }
    
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Alert>> getByStatus(@PathVariable String status) {
        return ResponseEntity.ok(alertPushService.getAlertsByStatus(status.toUpperCase()));
    }
    
    @GetMapping("/range")
    public ResponseEntity<List<Alert>> getByTimeRange(
            @RequestParam String start,
            @RequestParam String end) {
        LocalDateTime startTime = LocalDateTime.parse(start, dateTimeFormatter);
        LocalDateTime endTime = LocalDateTime.parse(end, dateTimeFormatter);
        return ResponseEntity.ok(alertPushService.getAlertsByTimeRange(startTime, endTime));
    }
    
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end) {
        
        LocalDateTime startTime = start != null 
            ? LocalDateTime.parse(start, dateTimeFormatter)
            : LocalDateTime.now().minusDays(1);
        LocalDateTime endTime = end != null 
            ? LocalDateTime.parse(end, dateTimeFormatter)
            : LocalDateTime.now();
        
        return ResponseEntity.ok(alertPushService.getAlertStatistics(startTime, endTime));
    }
    
    @PostMapping("/acknowledge/{id}")
    public ResponseEntity<Alert> acknowledgeAlert(
            @PathVariable Long id,
            @RequestParam(required = false) String acknowledgedBy) {
        if (acknowledgedBy == null) {
            acknowledgedBy = "SYSTEM";
        }
        Alert acknowledged = alertPushService.acknowledgeAlert(id, acknowledgedBy);
        if (acknowledged != null) {
            return ResponseEntity.ok(acknowledged);
        }
        return ResponseEntity.notFound().build();
    }
    
    @PostMapping("/dismiss/{id}")
    public ResponseEntity<Alert> dismissAlert(
            @PathVariable Long id,
            @RequestParam(required = false, defaultValue = "手动忽略") String remark) {
        Alert dismissed = alertPushService.dismissAlert(id, remark);
        if (dismissed != null) {
            return ResponseEntity.ok(dismissed);
        }
        return ResponseEntity.notFound().build();
    }
    
    @GetMapping("/severity-config")
    public ResponseEntity<Map<String, Object>> getSeverityConfig() {
        Map<String, Object> config = Map.of(
            "levels", alertPushService.getSeverityLevels(),
            "names", alertPushService.getSeverityNames(),
            "colors", alertPushService.getSeverityColors()
        );
        return ResponseEntity.ok(config);
    }
}
