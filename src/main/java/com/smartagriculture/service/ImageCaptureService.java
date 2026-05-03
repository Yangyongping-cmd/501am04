package com.smartagriculture.service;

import com.smartagriculture.config.CameraConfig;
import com.smartagriculture.config.EdgeNodeConfig;
import com.smartagriculture.model.ImageData;
import com.smartagriculture.repository.ImageDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ImageCaptureService {
    
    private final ImageDataRepository imageDataRepository;
    private final CameraConfig cameraConfig;
    private final EdgeNodeConfig edgeNodeConfig;
    
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyyMMdd");
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HHmmssSSS");
    private final Random random = new Random();
    
    private static final String[] PEST_SAMPLES = {
        "稻飞虱", "稻纵卷叶螟", "二化螟", "稻瘟病", "纹枯病",
        "白叶枯病", "稻曲病", "蚜虫", "红蜘蛛", "小菜蛾"
    };
    
    @Transactional
    public ImageData captureImage() {
        LocalDateTime now = LocalDateTime.now();
        String dateStr = now.format(dateFormatter);
        String timeStr = now.format(timeFormatter);
        
        Path storagePath = Paths.get(cameraConfig.getImageStoragePath(), dateStr);
        try {
            if (!Files.exists(storagePath)) {
                Files.createDirectories(storagePath);
            }
        } catch (IOException e) {
            log.error("创建图像存储目录失败: {}", e.getMessage());
        }
        
        String imageId = UUID.randomUUID().toString().substring(0, 8);
        String filename = String.format("IMG_%s_%s_%s.jpg", edgeNodeConfig.getId(), timeStr, imageId);
        Path imagePath = storagePath.resolve(filename);
        
        BufferedImage simulatedImage = generateSimulatedImage();
        
        try {
            ImageIO.write(simulatedImage, "jpg", imagePath.toFile());
            log.debug("图像已保存到: {}", imagePath);
        } catch (IOException e) {
            log.error("保存图像失败: {}", e.getMessage());
        }
        
        boolean hasPest = random.nextDouble() < 0.15;
        
        ImageData imageData = new ImageData();
        imageData.setTimestamp(now);
        imageData.setCameraId("CAM-" + edgeNodeConfig.getId());
        imageData.setImagePath(imagePath.toString());
        imageData.setWidth(cameraConfig.getWidth());
        imageData.setHeight(cameraConfig.getHeight());
        imageData.setFormat("JPG");
        imageData.setFileSize(imagePath.toFile().length());
        imageData.setHasPest(hasPest);
        imageData.setLocation(edgeNodeConfig.getName());
        imageData.setLatitude(edgeNodeConfig.getLocation().getLatitude());
        imageData.setLongitude(edgeNodeConfig.getLocation().getLongitude());
        
        if (hasPest) {
            String detectedPest = PEST_SAMPLES[random.nextInt(PEST_SAMPLES.length)];
            imageData.setDetectedPestType(detectedPest);
            imageData.setPestConfidence(0.7 + random.nextDouble() * 0.3);
            log.warn("图像检测到潜在病虫害迹象: {}, 置信度: {:.2f}", detectedPest, imageData.getPestConfidence());
        }
        
        ImageData saved = imageDataRepository.save(imageData);
        log.info("图像采集完成: ID={}, 尺寸={}x{}, 病虫害检测={}", 
            saved.getId(), saved.getWidth(), saved.getHeight(), saved.getHasPest());
        
        return saved;
    }
    
    private BufferedImage generateSimulatedImage() {
        int width = cameraConfig.getWidth() / 4;
        int height = cameraConfig.getHeight() / 4;
        
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        
        Color baseGreen = new Color(34, 139, 34);
        g.setColor(baseGreen);
        g.fillRect(0, 0, width, height);
        
        for (int i = 0; i < 200; i++) {
            int x = random.nextInt(width);
            int y = random.nextInt(height);
            int variation = random.nextInt(40) - 20;
            Color pixelColor = new Color(
                Math.max(0, Math.min(255, baseGreen.getRed() + variation)),
                Math.max(0, Math.min(255, baseGreen.getGreen() + variation)),
                Math.max(0, Math.min(255, baseGreen.getBlue() + variation))
            );
            g.setColor(pixelColor);
            g.fillRect(x, y, 2, 2);
        }
        
        int plantCount = 5 + random.nextInt(10);
        for (int i = 0; i < plantCount; i++) {
            int x = random.nextInt(width - 30) + 15;
            int y = height / 2 + random.nextInt(height / 2) - 30;
            
            g.setColor(new Color(139, 69, 19));
            g.fillRect(x - 2, y, 4, 30 + random.nextInt(20));
            
            g.setColor(new Color(0, 128, 0));
            g.fillOval(x - 15, y - 10, 30, 20);
            g.fillOval(x - 10, y - 20, 20, 15);
        }
        
        g.dispose();
        return image;
    }
    
    public List<ImageData> getLatestImages(int count) {
        return imageDataRepository.findAllOrderByTimestampDesc(
            PageRequest.of(0, count, Sort.by(Sort.Direction.DESC, "timestamp"))
        );
    }
    
    public List<ImageData> getPestDetectedImages(int count) {
        return imageDataRepository.findByHasPestOrderByTimestampDesc(true);
    }
    
    public Optional<ImageData> getImageById(Long id) {
        return imageDataRepository.findById(id);
    }
    
    public Optional<ImageData> getLatestImage() {
        return imageDataRepository.findTopByOrderByTimestampDesc();
    }
    
    public List<ImageData> getImagesByTimeRange(LocalDateTime start, LocalDateTime end) {
        return imageDataRepository.findByTimestampBetweenOrderByTimestamp(start, end);
    }
    
    public Map<String, Long> getImageStatistics(LocalDateTime start, LocalDateTime end) {
        Map<String, Long> stats = new java.util.HashMap<>();
        stats.put("totalImages", imageDataRepository.countByTimeRange(start, end));
        stats.put("pestDetected", imageDataRepository.countPestDetectedByTimeRange(start, end));
        stats.put("totalInDatabase", imageDataRepository.count());
        return stats;
    }
    
    @Transactional
    public void updateImageDetectionResult(Long imageId, boolean hasPest, String pestType, Double confidence) {
        imageDataRepository.findById(imageId).ifPresent(imageData -> {
            imageData.setHasPest(hasPest);
            imageData.setDetectedPestType(pestType);
            imageData.setPestConfidence(confidence);
            imageDataRepository.save(imageData);
            log.info("更新图像检测结果: ID={}, hasPest={}, pestType={}, confidence={}",
                imageId, hasPest, pestType, confidence);
        });
    }
}
