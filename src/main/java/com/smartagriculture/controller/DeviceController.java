package com.smartagriculture.controller;

import com.smartagriculture.model.DeviceControl;
import com.smartagriculture.service.DeviceControlService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class DeviceController {
    
    private final DeviceControlService deviceControlService;
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @GetMapping("/latest")
    public ResponseEntity<List<DeviceControl>> getLatestControls(
            @RequestParam(defaultValue = "20") int count) {
        return ResponseEntity.ok(deviceControlService.getLatestControls(count));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<DeviceControl> getControlById(@PathVariable Long id) {
        Optional<DeviceControl> control = deviceControlService.getControlById(id);
        return control.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
    
    @GetMapping("/type/{deviceType}")
    public ResponseEntity<List<DeviceControl>> getByDeviceType(@PathVariable String deviceType) {
        return ResponseEntity.ok(deviceControlService.getControlsByDeviceType(deviceType.toUpperCase()));
    }
    
    @GetMapping("/status/{status}")
    public ResponseEntity<List<DeviceControl>> getByStatus(@PathVariable String status) {
        return ResponseEntity.ok(deviceControlService.getControlsByStatus(status.toUpperCase()));
    }
    
    @GetMapping("/range")
    public ResponseEntity<List<DeviceControl>> getByTimeRange(
            @RequestParam String start,
            @RequestParam String end) {
        LocalDateTime startTime = LocalDateTime.parse(start, dateTimeFormatter);
        LocalDateTime endTime = LocalDateTime.parse(end, dateTimeFormatter);
        return ResponseEntity.ok(deviceControlService.getControlsByTimeRange(startTime, endTime));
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
        
        return ResponseEntity.ok(deviceControlService.getDeviceStatistics(startTime, endTime));
    }
    
    @PostMapping("/irrigation/start")
    public ResponseEntity<DeviceControl> startIrrigation(
            @RequestParam(defaultValue = "300") int duration,
            @RequestParam(required = false, defaultValue = "手动操作") String reason) {
        DeviceControl control = deviceControlService.startIrrigation(duration, reason, "MANUAL");
        return ResponseEntity.ok(control);
    }
    
    @PostMapping("/sprayer/start")
    public ResponseEntity<DeviceControl> startSprayer(
            @RequestParam(defaultValue = "60") int duration,
            @RequestParam(defaultValue = "2.5") Double dosage,
            @RequestParam(required = false, defaultValue = "手动操作") String reason) {
        DeviceControl control = deviceControlService.startSprayer(duration, dosage, reason, "MANUAL", null);
        return ResponseEntity.ok(control);
    }
    
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getDeviceStatus() {
        Map<String, Object> status = Map.of(
            "mqttConnected", deviceControlService.isMqttConnected(),
            "deviceTypes", deviceControlService.getDeviceTypes(),
            "deviceNames", deviceControlService.getDeviceNames()
        );
        return ResponseEntity.ok(status);
    }
    
    @GetMapping("/types")
    public ResponseEntity<Map<String, Object>> getDeviceTypes() {
        Map<String, Object> result = Map.of(
            "types", deviceControlService.getDeviceTypes(),
            "names", deviceControlService.getDeviceNames()
        );
        return ResponseEntity.ok(result);
    }
}
