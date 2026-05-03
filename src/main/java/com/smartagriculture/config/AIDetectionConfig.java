package com.smartagriculture.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "ai.pest-detection")
public class AIDetectionConfig {
    
    private String modelPath = "./models/pest_detection_model.tflite";
    private String labelPath = "./models/pest_labels.txt";
    private Double confidenceThreshold = 0.7;
    private Integer topK = 5;
    private Boolean enableGpu = false;
    private Integer numThreads = 4;
}
