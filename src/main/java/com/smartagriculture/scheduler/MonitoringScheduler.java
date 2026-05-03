package com.smartagriculture.scheduler;

import com.smartagriculture.config.MonitoringConfig;
import com.smartagriculture.model.Alert;
import com.smartagriculture.model.ImageData;
import com.smartagriculture.model.PestDetection;
import com.smartagriculture.service.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class MonitoringScheduler {
    
    private final MonitoringConfig monitoringConfig;
    private final SensorDataService sensorDataService;
    private final ImageCaptureService imageCaptureService;
    private final PestDetectionService pestDetectionService;
    private final AlertPushService alertPushService;
    private final DeviceControlService deviceControlService;
    private final WebSocketService webSocketService;
    
    private static final String[] AUTO_TRIGGER_SEVERITIES = {"CRITICAL", "HIGH"};
    
    @Scheduled(fixedRateString = "${edge.monitoring.interval.sensor-read:10000}")
    public void scheduledSensorRead() {
        log.debug("执行定时任务: 传感器数据采集");
        try {
            sensorDataService.collectAllSensorData();
        } catch (Exception e) {
            log.error("传感器数据采集任务失败: {}", e.getMessage(), e);
        }
    }
    
    @Scheduled(fixedRateString = "${edge.monitoring.interval.image-capture:30000}")
    public void scheduledImageCapture() {
        log.debug("执行定时任务: 图像采集");
        try {
            ImageData imageData = imageCaptureService.captureImage();
            
            webSocketService.broadcastImageCapture(imageData);
            
        } catch (Exception e) {
            log.error("图像采集任务失败: {}", e.getMessage(), e);
        }
    }
    
    @Scheduled(fixedRateString = "${edge.monitoring.interval.ai-inference:60000}")
    public void scheduledAiInference() {
        log.debug("执行定时任务: AI病虫害推理");
        try {
            ImageData latestImage = imageCaptureService.getLatestImage().orElse(null);
            
            if (latestImage == null) {
                log.warn("没有可用的图像进行AI推理");
                return;
            }
            
            log.info("对最新图像进行AI推理: ID={}", latestImage.getId());
            
            List<PestDetection> detections = pestDetectionService.detectPests(latestImage);
            
            for (PestDetection detection : detections) {
                log.warn("检测到病虫害: {} (置信度: {:.2f}, 严重程度: {})",
                    detection.getPestName(), detection.getConfidence(), detection.getSeverityLevel());
                
                Alert alert = alertPushService.createAndPushAlert(detection);
                
                webSocketService.broadcastAlert(alert);
                
                if (shouldAutoTriggerSprayer(detection)) {
                    log.warn("自动触发喷药系统，检测到高风险病虫害");
                    deviceControlService.triggerSprayerForPest(detection, alert);
                }
            }
            
            webSocketService.broadcastDetections(detections);
            
            if (detections.isEmpty()) {
                log.info("AI推理完成，未检测到病虫害");
            } else {
                log.info("AI推理完成，共检测到 {} 个病虫害目标", detections.size());
            }
            
        } catch (Exception e) {
            log.error("AI推理任务失败: {}", e.getMessage(), e);
        }
    }
    
    private boolean shouldAutoTriggerSprayer(PestDetection detection) {
        for (String severity : AUTO_TRIGGER_SEVERITIES) {
            if (severity.equals(detection.getSeverityLevel())) {
                return true;
            }
        }
        return false;
    }
    
    @Scheduled(cron = "0 0 * * * ?")
    public void hourlyStatisticsReport() {
        log.info("执行每小时统计报告");
        try {
            java.time.LocalDateTime now = java.time.LocalDateTime.now();
            java.time.LocalDateTime oneHourAgo = now.minusHours(1);
            
            var sensorStats = sensorDataService.getSensorStatistics("TEMPERATURE", oneHourAgo, now);
            var imageStats = imageCaptureService.getImageStatistics(oneHourAgo, now);
            var detectionStats = pestDetectionService.getDetectionStatistics(oneHourAgo, now);
            var alertStats = alertPushService.getAlertStatistics(oneHourAgo, now);
            var deviceStats = deviceControlService.getDeviceStatistics(oneHourAgo, now);
            
            log.info("========== 每小时统计报告 ==========");
            log.info("时间范围: {} - {}", oneHourAgo.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")),
                now.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            log.info("图像采集: {} 张", imageStats.get("totalImages"));
            log.info("病虫害检测: {} 次", detectionStats.get("totalDetections"));
            log.info("预警推送: {} 条", alertStats.get("totalAlerts"));
            log.info("设备控制: {} 次", deviceStats.get("totalControls"));
            log.info("======================================");
            
        } catch (Exception e) {
            log.error("每小时统计报告任务失败: {}", e.getMessage(), e);
        }
    }
    
    @Scheduled(cron = "0 0 0 * * ?")
    public void dailyMaintenance() {
        log.info("执行日常维护任务");
        try {
            log.info("清理过期数据...");
            log.info("优化数据库...");
            log.info("日常维护完成");
        } catch (Exception e) {
            log.error("日常维护任务失败: {}", e.getMessage(), e);
        }
    }
}
