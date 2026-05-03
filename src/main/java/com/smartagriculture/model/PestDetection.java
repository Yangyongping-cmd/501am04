package com.smartagriculture.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "pest_detection", indexes = {
    @Index(name = "idx_detection_timestamp", columnList = "timestamp"),
    @Index(name = "idx_detection_confirmed", columnList = "isConfirmed"),
    @Index(name = "idx_detection_severity", columnList = "severityLevel")
})
public class PestDetection {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @ManyToOne
    @JoinColumn(name = "image_data_id")
    private ImageData imageData;
    
    @Column(length = 100)
    private String pestType;
    
    @Column(length = 200)
    private String pestName;
    
    @Column(nullable = false)
    private Double confidence;
    
    @Column(length = 20)
    private String severityLevel;
    
    private Integer pestCount;
    
    @Column(length = 1000)
    private String description;
    
    @Column(length = 2000)
    private String recommendation;
    
    private Integer bboxX;
    private Integer bboxY;
    private Integer bboxWidth;
    private Integer bboxHeight;
    
    private Boolean isConfirmed = false;
    
    @Column(length = 20)
    private String status;
    
    @Column(length = 1000)
    private String additionalInfo;
    
    @OneToMany(mappedBy = "pestDetection", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Alert> alerts = new ArrayList<>();
    
    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
        if (status == null) {
            status = "DETECTED";
        }
        calculateSeverityLevel();
    }
    
    public void calculateSeverityLevel() {
        if (confidence >= 0.9) {
            this.severityLevel = "CRITICAL";
        } else if (confidence >= 0.8) {
            this.severityLevel = "HIGH";
        } else if (confidence >= 0.7) {
            this.severityLevel = "MEDIUM";
        } else {
            this.severityLevel = "LOW";
        }
    }
}
