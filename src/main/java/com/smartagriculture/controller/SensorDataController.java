package com.smartagriculture.controller;

import com.smartagriculture.model.SensorData;
import com.smartagriculture.service.SensorDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sensors")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class SensorDataController {
    
    private final SensorDataService sensorDataService;
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @GetMapping("/latest")
    public ResponseEntity<List<SensorData>> getLatestSensorData(
            @RequestParam(defaultValue = "20") int count) {
        return ResponseEntity.ok(sensorDataService.getLatestSensorData(count));
    }
    
    @GetMapping("/type/{sensorType}")
    public ResponseEntity<List<SensorData>> getBySensorType(
            @PathVariable String sensorType,
            @RequestParam(defaultValue = "100") int count) {
        return ResponseEntity.ok(sensorDataService.getLatestBySensorType(sensorType, count));
    }
    
    @GetMapping("/range")
    public ResponseEntity<List<SensorData>> getByTimeRange(
            @RequestParam String start,
            @RequestParam String end) {
        LocalDateTime startTime = LocalDateTime.parse(start, dateTimeFormatter);
        LocalDateTime endTime = LocalDateTime.parse(end, dateTimeFormatter);
        return ResponseEntity.ok(sensorDataService.getSensorDataByTimeRange(startTime, endTime));
    }
    
    @GetMapping("/statistics/{sensorType}")
    public ResponseEntity<Map<String, Object>> getSensorStatistics(
            @PathVariable String sensorType,
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end) {
        
        LocalDateTime startTime = start != null 
            ? LocalDateTime.parse(start, dateTimeFormatter)
            : LocalDateTime.now().minusHours(24);
        LocalDateTime endTime = end != null 
            ? LocalDateTime.parse(end, dateTimeFormatter)
            : LocalDateTime.now();
        
        return ResponseEntity.ok(sensorDataService.getSensorStatistics(sensorType, startTime, endTime));
    }
    
    @PostMapping("/collect")
    public ResponseEntity<SensorData> collectSensorData(@RequestParam String sensorType) {
        return ResponseEntity.ok(sensorDataService.collectSensorData(sensorType));
    }
    
    @PostMapping("/collect-all")
    public ResponseEntity<List<SensorData>> collectAllSensorData() {
        return ResponseEntity.ok(sensorDataService.collectAllSensorData());
    }
    
    @GetMapping("/types")
    public ResponseEntity<List<String>> getSensorTypes() {
        return ResponseEntity.ok(sensorDataService.getAllSensorTypes());
    }
    
    @GetMapping("/units")
    public ResponseEntity<Map<String, String>> getSensorUnits() {
        return ResponseEntity.ok(sensorDataService.getSensorUnits());
    }
}
