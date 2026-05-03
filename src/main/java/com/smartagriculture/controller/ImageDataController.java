package com.smartagriculture.controller;

import com.smartagriculture.model.ImageData;
import com.smartagriculture.service.ImageCaptureService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/images")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ImageDataController {
    
    private final ImageCaptureService imageCaptureService;
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    @GetMapping("/latest")
    public ResponseEntity<List<ImageData>> getLatestImages(
            @RequestParam(defaultValue = "20") int count) {
        return ResponseEntity.ok(imageCaptureService.getLatestImages(count));
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<ImageData> getImageById(@PathVariable Long id) {
        Optional<ImageData> imageData = imageCaptureService.getImageById(id);
        return imageData.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
    
    @GetMapping("/latest-image")
    public ResponseEntity<ImageData> getLatestImage() {
        Optional<ImageData> imageData = imageCaptureService.getLatestImage();
        return imageData.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
    
    @GetMapping("/pest-detected")
    public ResponseEntity<List<ImageData>> getPestDetectedImages(
            @RequestParam(defaultValue = "50") int count) {
        return ResponseEntity.ok(imageCaptureService.getPestDetectedImages(count));
    }
    
    @GetMapping("/range")
    public ResponseEntity<List<ImageData>> getByTimeRange(
            @RequestParam String start,
            @RequestParam String end) {
        LocalDateTime startTime = LocalDateTime.parse(start, dateTimeFormatter);
        LocalDateTime endTime = LocalDateTime.parse(end, dateTimeFormatter);
        return ResponseEntity.ok(imageCaptureService.getImagesByTimeRange(startTime, endTime));
    }
    
    @GetMapping("/statistics")
    public ResponseEntity<Map<String, Long>> getStatistics(
            @RequestParam(required = false) String start,
            @RequestParam(required = false) String end) {
        
        LocalDateTime startTime = start != null 
            ? LocalDateTime.parse(start, dateTimeFormatter)
            : LocalDateTime.now().minusDays(1);
        LocalDateTime endTime = end != null 
            ? LocalDateTime.parse(end, dateTimeFormatter)
            : LocalDateTime.now();
        
        return ResponseEntity.ok(imageCaptureService.getImageStatistics(startTime, endTime));
    }
    
    @PostMapping("/capture")
    public ResponseEntity<ImageData> captureImage() {
        return ResponseEntity.ok(imageCaptureService.captureImage());
    }
}
