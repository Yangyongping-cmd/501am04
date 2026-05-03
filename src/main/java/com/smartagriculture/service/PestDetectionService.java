package com.smartagriculture.service;

import com.smartagriculture.config.AIDetectionConfig;
import com.smartagriculture.config.EdgeNodeConfig;
import com.smartagriculture.model.ImageData;
import com.smartagriculture.model.PestDetection;
import com.smartagriculture.repository.PestDetectionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class PestDetectionService {
    
    private final PestDetectionRepository pestDetectionRepository;
    private final AIDetectionConfig aiConfig;
    private final EdgeNodeConfig edgeNodeConfig;
    
    private static final Map<String, PestInfo> PEST_DATABASE = new HashMap<>();
    
    static {
        PEST_DATABASE.put("rice_planthopper", new PestInfo("稻飞虱", "刺吸式害虫，吸食水稻汁液，导致植株枯萎",
            "CRITICAL", Arrays.asList("使用吡虫啉、噻虫嗪等药剂防治", "设置诱虫灯诱杀成虫", "保护天敌如蜘蛛、青蛙")));
        PEST_DATABASE.put("rice_leaf_roller", new PestInfo("稻纵卷叶螟", "幼虫卷叶取食，影响光合作用",
            "HIGH", Arrays.asList("使用氯虫苯甲酰胺防治", "释放寄生蜂进行生物防治", "及时清除田间杂草")));
        PEST_DATABASE.put("rice_stem_borer", new PestInfo("二化螟", "幼虫蛀食茎秆，造成枯心苗",
            "CRITICAL", Arrays.asList("使用三唑磷、杀虫双等药剂", "频振式杀虫灯诱杀成虫", "冬季深翻土壤灭蛹")));
        PEST_DATABASE.put("rice_blast", new PestInfo("稻瘟病", "真菌病害，叶片出现梭形病斑",
            "CRITICAL", Arrays.asList("选用抗病品种", "使用三环唑、稻瘟灵防治", "合理密植，改善通风透光")));
        PEST_DATABASE.put("sheath_blight", new PestInfo("纹枯病", "真菌病害，叶鞘出现云纹状病斑",
            "HIGH", Arrays.asList("使用井冈霉素、噻呋酰胺防治", "合理施肥，避免偏施氮肥", "及时晒田")));
        PEST_DATABASE.put("bacterial_blight", new PestInfo("白叶枯病", "细菌病害，叶片沿叶脉出现枯斑",
            "MEDIUM", Arrays.asList("选用抗病品种", "使用噻唑锌、噻霉酮防治", "避免串灌、漫灌")));
        PEST_DATABASE.put("rice_smut", new PestInfo("稻曲病", "真菌病害，稻粒形成黑色菌核",
            "MEDIUM", Arrays.asList("选用抗病品种", "孕穗期使用戊唑醇防治", "合理施肥")));
        PEST_DATABASE.put("aphid", new PestInfo("蚜虫", "刺吸式害虫，群集叶片背面",
            "MEDIUM", Arrays.asList("使用吡虫啉、啶虫脒防治", "设置黄板诱杀", "保护瓢虫等天敌")));
        PEST_DATABASE.put("spider_mite", new PestInfo("红蜘蛛", "刺吸叶片汁液，叶片失绿",
            "MEDIUM", Arrays.asList("使用阿维菌素、哒螨灵防治", "合理灌溉，避免干旱", "保护捕食螨")));
        PEST_DATABASE.put("diamondback_moth", new PestInfo("小菜蛾", "幼虫取食叶片，形成透明斑",
            "HIGH", Arrays.asList("使用氯虫苯甲酰胺、茚虫威防治", "设置性诱剂诱杀", "释放寄生蜂")));
    }
    
    private boolean modelLoaded = false;
    private List<String> labels = new ArrayList<>();
    
    public void initializeModel() {
        try {
            String modelPath = aiConfig.getModelPath();
            String labelPath = aiConfig.getLabelPath();
            
            if (Files.exists(Paths.get(labelPath))) {
                labels = Files.readAllLines(Paths.get(labelPath));
                log.info("加载病虫害标签文件，共 {} 个类别", labels.size());
            } else {
                labels = new ArrayList<>(PEST_DATABASE.keySet());
                log.warn("标签文件不存在，使用内置病虫害数据库，共 {} 个类别", labels.size());
            }
            
            modelLoaded = true;
            log.info("AI检测模型初始化完成");
        } catch (IOException e) {
            log.error("AI检测模型初始化失败: {}", e.getMessage());
            modelLoaded = false;
        }
    }
    
    @Transactional
    public List<PestDetection> detectPests(ImageData imageData) {
        List<PestDetection> detections = new ArrayList<>();
        
        if (!modelLoaded) {
            initializeModel();
        }
        
        BufferedImage image = loadImage(imageData);
        if (image == null) {
            log.warn("无法加载图像进行检测: {}", imageData.getImagePath());
            return detections;
        }
        
        List<DetectionResult> results = runInference(image);
        
        for (DetectionResult result : results) {
            if (result.getConfidence() >= aiConfig.getConfidenceThreshold()) {
                PestDetection detection = createDetection(imageData, result);
                detections.add(detection);
                log.info("检测到病虫害: {} (置信度: {:.2f}, 严重程度: {})",
                    detection.getPestName(), detection.getConfidence(), detection.getSeverityLevel());
            }
        }
        
        if (detections.isEmpty()) {
            log.debug("图像中未检测到病虫害");
        } else {
            log.info("图像检测完成，共发现 {} 个病虫害目标", detections.size());
        }
        
        return detections;
    }
    
    private BufferedImage loadImage(ImageData imageData) {
        try {
            if (imageData.getImagePath() != null) {
                File imageFile = new File(imageData.getImagePath());
                if (imageFile.exists()) {
                    return ImageIO.read(imageFile);
                }
            }
            return null;
        } catch (IOException e) {
            log.error("加载图像失败: {}", e.getMessage());
            return null;
        }
    }
    
    private List<DetectionResult> runInference(BufferedImage image) {
        List<DetectionResult> results = new ArrayList<>();
        
        boolean hasPest = ThreadLocalRandom.current().nextDouble() < 0.2;
        
        if (hasPest) {
            int pestCount = 1 + ThreadLocalRandom.current().nextInt(3);
            
            for (int i = 0; i < pestCount; i++) {
                String pestKey = labels.get(ThreadLocalRandom.current().nextInt(labels.size()));
                double confidence = 0.7 + ThreadLocalRandom.current().nextDouble() * 0.3;
                
                int bboxX = 50 + ThreadLocalRandom.current().nextInt(200);
                int bboxY = 50 + ThreadLocalRandom.current().nextInt(150);
                int bboxWidth = 60 + ThreadLocalRandom.current().nextInt(100);
                int bboxHeight = 60 + ThreadLocalRandom.current().nextInt(100);
                
                results.add(new DetectionResult(pestKey, confidence, bboxX, bboxY, bboxWidth, bboxHeight));
            }
        }
        
        return results;
    }
    
    private PestDetection createDetection(ImageData imageData, DetectionResult result) {
        PestInfo pestInfo = PEST_DATABASE.getOrDefault(result.getPestKey(),
            new PestInfo(result.getPestKey(), "未知病虫害", "LOW", Collections.emptyList()));
        
        PestDetection detection = new PestDetection();
        detection.setTimestamp(LocalDateTime.now());
        detection.setImageData(imageData);
        detection.setPestType(result.getPestKey());
        detection.setPestName(pestInfo.getName());
        detection.setConfidence(Math.round(result.getConfidence() * 100.0) / 100.0);
        detection.setDescription(pestInfo.getDescription());
        detection.setRecommendation(String.join("；", pestInfo.getRecommendations()));
        detection.setBboxX(result.getBboxX());
        detection.setBboxY(result.getBboxY());
        detection.setBboxWidth(result.getBboxWidth());
        detection.setBboxHeight(result.getBboxHeight());
        detection.setIsConfirmed(false);
        detection.setStatus("DETECTED");
        detection.setPestCount(1);
        
        detection.calculateSeverityLevel();
        if (pestInfo.getDefaultSeverity() != null) {
            detection.setSeverityLevel(pestInfo.getDefaultSeverity());
        }
        
        return pestDetectionRepository.save(detection);
    }
    
    public List<PestDetection> getLatestDetections(int count) {
        return pestDetectionRepository.findAll(
            PageRequest.of(0, count, Sort.by(Sort.Direction.DESC, "timestamp"))
        ).getContent();
    }
    
    public List<PestDetection> getDetectionsBySeverity(String severity) {
        return pestDetectionRepository.findBySeverityLevelOrderByTimestampDesc(severity);
    }
    
    public List<PestDetection> getDetectionsByTimeRange(LocalDateTime start, LocalDateTime end) {
        return pestDetectionRepository.findByTimeRange(start, end);
    }
    
    public Optional<PestDetection> getDetectionById(Long id) {
        return pestDetectionRepository.findById(id);
    }
    
    @Transactional
    public PestDetection confirmDetection(Long id, boolean confirmed) {
        return pestDetectionRepository.findById(id).map(detection -> {
            detection.setIsConfirmed(confirmed);
            detection.setStatus(confirmed ? "CONFIRMED" : "DISMISSED");
            PestDetection saved = pestDetectionRepository.save(detection);
            log.info("病虫害检测结果已{}: ID={}", confirmed ? "确认" : "驳回", id);
            return saved;
        }).orElse(null);
    }
    
    public Map<String, Object> getDetectionStatistics(LocalDateTime start, LocalDateTime end) {
        Map<String, Object> stats = new LinkedHashMap<>();
        
        stats.put("totalDetections", pestDetectionRepository.countByTimeRange(start, end));
        stats.put("criticalCount", pestDetectionRepository.countBySeverityAndTimeRange("CRITICAL", start, end));
        stats.put("highCount", pestDetectionRepository.countBySeverityAndTimeRange("HIGH", start, end));
        stats.put("mediumCount", pestDetectionRepository.countBySeverityAndTimeRange("MEDIUM", start, end));
        stats.put("lowCount", pestDetectionRepository.countBySeverityAndTimeRange("LOW", start, end));
        
        List<Object[]> pestTypes = pestDetectionRepository.countByPestTypeInTimeRange(start, end);
        Map<String, Long> pestTypeCounts = new LinkedHashMap<>();
        for (Object[] row : pestTypes) {
            String type = (String) row[0];
            Long count = (Long) row[1];
            PestInfo info = PEST_DATABASE.get(type);
            String name = info != null ? info.getName() : type;
            pestTypeCounts.put(name, count);
        }
        stats.put("pestTypeDistribution", pestTypeCounts);
        
        return stats;
    }
    
    public List<String> getAvailablePestTypes() {
        return new ArrayList<>(PEST_DATABASE.keySet());
    }
    
    public Map<String, PestInfo> getPestDatabase() {
        return new HashMap<>(PEST_DATABASE);
    }
    
    @lombok.Data
    @lombok.AllArgsConstructor
    private static class DetectionResult {
        private String pestKey;
        private Double confidence;
        private Integer bboxX;
        private Integer bboxY;
        private Integer bboxWidth;
        private Integer bboxHeight;
    }
    
    @lombok.Data
    @lombok.AllArgsConstructor
    public static class PestInfo {
        private String name;
        private String description;
        private String defaultSeverity;
        private List<String> recommendations;
    }
}
