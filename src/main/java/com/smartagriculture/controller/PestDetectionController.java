package com.smartagriculture.controller;

import com.smartagriculture.model.ImageData;
import com.smartagriculture.model.PestDetection;
import com.smartagriculture.service.ImageCaptureService;
import com.smartagriculture.service.PestDetectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/detections")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class PestDetectionController {
    
    private final PestDetectionService pestDetectionService;
    private final ImageCaptureService imageCaptureService;
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @GetMapping("/latest")
    public ResponseEntity<List<PestDetection>> getLatestDetections(
            @RequestParam(defaultValue = "20") int count) {
        return ResponseEntity.ok(pestDetectionService.getLatestDetections(count));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<PestDetection> getDetectionById(@PathVariable Long id) {
        Optional<PestDetection> detection = pestDetectionService.getDetectionById(id);
        return detection.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
    
    @GetMapping("/severity/{level}")
    public ResponseEntity<List<PestDetection>> getBySeverity(@PathVariable String level) {
        return ResponseEntity.ok(pestDetectionService.getDetectionsBySeverity(level.toUpperCase()));
    }
    
    @GetMapping("/range")
    public ResponseEntity<List<PestDetection>> getByTimeRange(
            @RequestParam String start,
            @RequestParam String end) {
        LocalDateTime startTime = LocalDateTime.parse(start, dateTimeFormatter);
        LocalDateTime endTime = LocalDateTime.parse(end, dateTimeFormatter);
        return ResponseEntity.ok(pestDetectionService.getDetectionsByTimeRange(startTime, endTime));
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
        
        return ResponseEntity.ok(pestDetectionService.getDetectionStatistics(startTime, endTime));
    }
    
    @PostMapping("/confirm/{id}")
    public ResponseEntity<PestDetection> confirmDetection(@PathVariable Long id) {
        PestDetection confirmed = pestDetectionService.confirmDetection(id, true);
        if (confirmed != null) {
            return ResponseEntity.ok(confirmed);
        }
        return ResponseEntity.notFound().build();
    }
    
    @PostMapping("/dismiss/{id}")
    public ResponseEntity<PestDetection> dismissDetection(@PathVariable Long id) {
        PestDetection dismissed = pestDetectionService.confirmDetection(id, false);
        if (dismissed != null) {
            return ResponseEntity.ok(dismissed);
        }
        return ResponseEntity.notFound().build();
    }
    
    @PostMapping("/detect")
    public ResponseEntity<List<PestDetection>> runDetection(@RequestParam(required = false) Long imageId) {
        ImageData imageData;
        
        if (imageId != null) {
            imageData = imageCaptureService.getImageById(imageId).orElse(null);
        } else {
            imageData = imageCaptureService.getLatestImage().orElse(null);
        }
        
        if (imageData == null) {
            return ResponseEntity.badRequest().build();
        }
        
        List<PestDetection> detections = pestDetectionService.detectPests(imageData);
        return ResponseEntity.ok(detections);
    }
    
    @GetMapping("/pest-database")
    public ResponseEntity<Map<String, Object>> getPestDatabase() {
        Map<String, Object> result = Map.of(
            "pestTypes", pestDetectionService.getAvailablePestTypes(),
            "pestDatabase", pestDetectionService.getPestDatabase()
        );
        return ResponseEntity.ok(result);
    }
}
