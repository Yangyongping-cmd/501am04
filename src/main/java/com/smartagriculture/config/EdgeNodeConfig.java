package com.smartagriculture.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "edge.node")
public class EdgeNodeConfig {
    
    private String id = "EDGE-001";
    private String name = "边缘计算节点";
    private Location location = new Location();
    
    @Data
    public static class Location {
        private Double latitude = 39.9042;
        private Double longitude = 116.4074;
    }
}
