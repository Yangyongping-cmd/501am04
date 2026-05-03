package com.smartagriculture.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "sensor_data", indexes = {
    @Index(name = "idx_sensor_timestamp", columnList = "timestamp"),
    @Index(name = "idx_sensor_type", columnList = "sensorType"),
    @Index(name = "idx_sensor_location", columnList = "location")
})
public class SensorData {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @Column(nullable = false, length = 50)
    private String sensorType;
    
    @Column(nullable = false)
    private Double value;
    
    @Column(length = 20)
    private String unit;
    
    @Column(length = 100)
    private String location;
    
    @Column(length = 50)
    private String deviceId;
    
    private Double latitude;
    private Double longitude;
    
    @Column(length = 500)
    private String extraInfo;
    
    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}
