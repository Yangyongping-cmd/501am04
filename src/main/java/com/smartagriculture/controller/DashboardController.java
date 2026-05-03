package com.smartagriculture.controller;

import com.smartagriculture.service.DashboardAggregationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DashboardController {
    
    private final DashboardAggregationService dashboardAggregationService;
    
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getSystemStatus() {
        return ResponseEntity.ok(dashboardAggregationService.getSystemStatus());
    }
    
    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> getDashboardOverview() {
        return ResponseEntity.ok(dashboardAggregationService.getDashboardOverview());
    }
    
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Object>> getStatistics(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end) {
        return ResponseEntity.ok(dashboardAggregationService.getAggregatedStatistics(start, end));
    }
    
    @GetMapping("/severity-config")
    public ResponseEntity<Map<String, Object>> getSeverityConfig() {
        return ResponseEntity.ok(dashboardAggregationService.getSeverityConfiguration());
    }
    
    @GetMapping("/sensor-types")
    public ResponseEntity<Map<String, Object>> getSensorTypes() {
        return ResponseEntity.ok(dashboardAggregationService.getSensorTypesConfiguration());
    }
    
    @GetMapping("/device-types")
    public ResponseEntity<Map<String, Object>> getDeviceTypes() {
        return ResponseEntity.ok(dashboardAggregationService.getDeviceTypesConfiguration());
    }
    
    @GetMapping("/pest-database")
    public ResponseEntity<Map<String, Object>> getPestDatabase() {
        return ResponseEntity.ok(dashboardAggregationService.getPestDatabaseInfo());
    }
}
