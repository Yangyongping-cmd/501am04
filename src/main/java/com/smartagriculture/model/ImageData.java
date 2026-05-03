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
@Table(name = "image_data", indexes = {
    @Index(name = "idx_image_timestamp", columnList = "timestamp"),
    @Index(name = "idx_image_camera_id", columnList = "cameraId"),
    @Index(name = "idx_image_has_pest", columnList = "hasPest")
})
public class ImageData {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(nullable = false)
    private LocalDateTime timestamp;
    
    @Column(length = 50)
    private String cameraId;
    
    @Column(length = 500)
    private String imagePath;
    
    @Column(length = 500)
    private String thumbnailPath;
    
    private Integer width;
    private Integer height;
    
    @Column(length = 50)
    private String format;
    
    private Long fileSize;
    
    private Boolean hasPest = false;
    
    private Double pestConfidence;
    
    @Column(length = 200)
    private String detectedPestType;
    
    @Column(length = 500)
    private String location;
    
    private Double latitude;
    private Double longitude;
    
    @Column(length = 1000)
    private String remark;
    
    @PrePersist
    protected void onCreate() {
        if (timestamp == null) {
            timestamp = LocalDateTime.now();
        }
    }
}
