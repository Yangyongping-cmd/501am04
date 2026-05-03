package com.smartagriculture.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "edge.monitoring")
public class MonitoringConfig {
    
    private Interval interval = new Interval();
    
    @Data
    public static class Interval {
        private Long imageCapture = 30000L;
        private Long sensorRead = 10000L;
        private Long aiInference = 60000L;
    }
}
