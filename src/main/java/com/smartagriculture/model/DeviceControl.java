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
@Table(name = "device_control", indexes = {
    @Index(name = "idx_device_control_timestamp", columnList = "timestamp"),
    @Index(name = "idx_device_control_device_id", columnList = "deviceId"),
    @Index(name = "idx_device_control_status", columnList = "status")
})
public class DeviceControl {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @Column(length = 50, nullable = false)
    private String deviceType;
    
    @Column(length = 100)
    private String deviceId;
    
    @Column(length = 50)
    private String deviceName;
    
    @Column(length = 20)
    private String action;
    
    private Integer duration;
    
    private Double dosage;
    
    @Column(length = 200)
    private String reason;
    
    @Column(length = 20)
    private String triggerType;
    
    @ManyToOne
    @JoinColumn(name = "pest_detection_id")
    private PestDetection triggeredByDetection;
    
    @ManyToOne
    @JoinColumn(name = "alert_id")
    private Alert triggeredByAlert;
    
    @Column(length = 20)
    private String status;
    
    private LocalDateTime executedTime;
    
    private LocalDateTime completedTime;
    
    @Column(length = 500)
    private String errorMessage;
    
    @Column(length = 1000)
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
