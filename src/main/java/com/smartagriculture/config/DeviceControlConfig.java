package com.smartagriculture.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "device.control")
public class DeviceControlConfig {
    
    private MqttConfig mqtt = new MqttConfig();
    private IrrigationConfig irrigation = new IrrigationConfig();
    private SprayerConfig sprayer = new SprayerConfig();
    
    @Data
    public static class MqttConfig {
        private String broker = "tcp://localhost:1883";
        private String clientId = "edge_controller_001";
        private String username = "admin";
        private String password = "admin";
        private Integer connectionTimeout = 30;
        private Integer keepAliveInterval = 60;
        private Boolean automaticReconnect = true;
    }
    
    @Data
    public static class IrrigationConfig {
        private String topic = "/device/irrigation/control";
        private Integer defaultDuration = 300;
        private Double flowRate = 10.0;
    }
    
    @Data
    public static class SprayerConfig {
        private String topic = "/device/sprayer/control";
        private Integer defaultDuration = 60;
        private Double dosage = 2.5;
    }
}
