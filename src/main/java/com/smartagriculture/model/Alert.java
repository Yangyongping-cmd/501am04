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
@Table(name = "alert", indexes = {
    @Index(name = "idx_alert_timestamp", columnList = "timestamp"),
    @Index(name = "idx_alert_type", columnList = "alertType"),
    @Index(name = "idx_alert_status", columnList = "status"),
    @Index(name = "idx_alert_level", columnList = "alertLevel")
})
public class Alert {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @Column(length = 50, nullable = false)
    private String alertType;
    
    @Column(length = 20)
    private String alertLevel;
    
    @Column(length = 500)
    private String title;
    
    @Column(length = 2000)
    private String message;
    
    @ManyToOne
    @JoinColumn(name = "pest_detection_id")
    private PestDetection pestDetection;
    
    @ManyToOne
    @JoinColumn(name = "sensor_data_id")
    private SensorData sensorData;
    
    @Column(length = 1000)
    private String recommendation;
    
    @Column(length = 20)
    private String status;
    
    @Column(length = 50)
    private String recipient;
    
    @Column(length = 20)
    private String channel;
    
    private LocalDateTime sentTime;
    
    private LocalDateTime acknowledgedTime;
    
    @Column(length = 50)
    private String acknowledgedBy;
    
    @Column(length = 500)
    private String remark;
    
    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
        if (status == null) {
            status = "PENDING";
        }
    }
}
