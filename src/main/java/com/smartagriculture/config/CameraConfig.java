package com.smartagriculture.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "edge.camera")
public class CameraConfig {
    
    private Integer deviceId = 0;
    private Integer width = 1280;
    private Integer height = 720;
    private Integer fps = 15;
    private Boolean saveImages = true;
    private String imageStoragePath = "./data/images/";
}
