package com.smartagriculture.service;

import com.smartagriculture.config.EdgeNodeConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DashboardAggregationService {
    
    private final EdgeNodeConfig edgeNodeConfig;
    private final SensorDataService sensorDataService;
    private final ImageCaptureService imageCaptureService;
    private final PestDetectionService pestDetectionService;
    private final AlertPushService alertPushService;
    private final DeviceControlService deviceControlService;
    private final WebSocketService webSocketService;
    
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String SYSTEM_NAME = "基于边缘计算的智慧农业病虫害实时监测与预警系统";
    private static final String SYSTEM_VERSION = "1.0.0";
    
    public Map<String, Object> getSystemStatus() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime oneDayAgo = now.minusDays(1);
        LocalDateTime oneHourAgo = now.minusHours(1);
        
        Map<String, Object> status = new LinkedHashMap<>();
        
        status.put("system", buildSystemInfo(now));
        
        var todayStats = calculatePeriodStatistics(oneDayAgo, now);
        status.put("todayStatistics", Map.of(
            "imagesCaptured", todayStats.imagesCount,
            "pestDetections", todayStats.detectionsCount,
            "alertsSent", todayStats.alertsCount,
            "deviceControls", todayStats.devicesCount,
            "criticalAlerts", todayStats.criticalAlertsCount
        ));
        
        var hourlyStats = calculatePeriodStatistics(oneHourAgo, now);
        status.put("hourlyStatistics", Map.of(
            "imagesCaptured", hourlyStats.imagesCount,
            "pestDetections", hourlyStats.detectionsCount,
            "alertsSent", hourlyStats.alertsCount
        ));
        
        log.debug("聚合系统状态数据完成");
        return status;
    }
    
    public Map<String, Object> getDashboardOverview() {
        Map<String, Object> overview = new LinkedHashMap<>();
        
        overview.put("latestSensorData", sensorDataService.getLatestSensorData(10));
        overview.put("latestImages", imageCaptureService.getLatestImages(5));
        overview.put("latestDetections", pestDetectionService.getLatestDetections(10));
        overview.put("latestAlerts", alertPushService.getLatestAlerts(10));
        overview.put("latestDeviceControls", deviceControlService.getLatestControls(10));
        overview.put("pendingAlerts", alertPushService.getAlertsByStatus("PENDING"));
        
        log.debug("聚合仪表板概览数据完成");
        return overview;
    }
    
    public Map<String, Object> getAggregatedStatistics(String start, String end) {
        LocalDateTime startTime = parseTimeOrDefault(start, LocalDateTime.now().minusDays(1));
        LocalDateTime endTime = parseTimeOrDefault(end, LocalDateTime.now());
        
        Map<String, Object> statistics = new LinkedHashMap<>();
        
        statistics.put("timeRange", Map.of(
            "start", startTime.format(dateTimeFormatter),
            "end", endTime.format(dateTimeFormatter)
        ));
        
        statistics.put("imageStatistics", imageCaptureService.getImageStatistics(startTime, endTime));
        statistics.put("detectionStatistics", pestDetectionService.getDetectionStatistics(startTime, endTime));
        statistics.put("alertStatistics", alertPushService.getAlertStatistics(startTime, endTime));
        statistics.put("deviceStatistics", deviceControlService.getDeviceStatistics(startTime, endTime));
        
        Map<String, Object> sensorStats = new LinkedHashMap<>();
        for (String type : sensorDataService.getAllSensorTypes()) {
            sensorStats.put(type, sensorDataService.getSensorStatistics(type, startTime, endTime));
        }
        statistics.put("sensorStatistics", sensorStats);
        
        log.debug("聚合统计数据完成，时间范围: {} - {}", startTime, endTime);
        return statistics;
    }
    
    public Map<String, Object> getSeverityConfiguration() {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("levels", alertPushService.getSeverityLevels());
        config.put("names", alertPushService.getSeverityNames());
        config.put("colors", alertPushService.getSeverityColors());
        return config;
    }
    
    public Map<String, Object> getSensorTypesConfiguration() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("types", sensorDataService.getAllSensorTypes());
        result.put("units", sensorDataService.getSensorUnits());
        return result;
    }
    
    public Map<String, Object> getDeviceTypesConfiguration() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("types", deviceControlService.getDeviceTypes());
        result.put("names", deviceControlService.getDeviceNames());
        return result;
    }
    
    public Map<String, Object> getPestDatabaseInfo() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pestTypes", pestDetectionService.getAvailablePestTypes());
        result.put("pestDatabase", pestDetectionService.getPestDatabase());
        return result;
    }
    
    private Map<String, Object> buildSystemInfo(LocalDateTime now) {
        return Map.of(
            "name", SYSTEM_NAME,
            "version", SYSTEM_VERSION,
            "nodeId", edgeNodeConfig.getId(),
            "nodeName", edgeNodeConfig.getName(),
            "location", Map.of(
                "latitude", edgeNodeConfig.getLocation().getLatitude(),
                "longitude", edgeNodeConfig.getLocation().getLongitude()
            ),
            "currentTime", now.format(dateTimeFormatter),
            "uptime", "运行中",
            "webSocketSessions", webSocketService.getActiveSessionCount(),
            "mqttConnected", deviceControlService.isMqttConnected()
        );
    }
    
    private PeriodStatistics calculatePeriodStatistics(LocalDateTime start, LocalDateTime end) {
        var imageStats = imageCaptureService.getImageStatistics(start, end);
        var detectionStats = pestDetectionService.getDetectionStatistics(start, end);
        var alertStats = alertPushService.getAlertStatistics(start, end);
        var deviceStats = deviceControlService.getDeviceStatistics(start, end);
        
        return new PeriodStatistics(
            (Long) imageStats.getOrDefault("totalImages", 0L),
            (Long) detectionStats.getOrDefault("totalDetections", 0L),
            (Long) alertStats.getOrDefault("totalAlerts", 0L),
            (Long) deviceStats.getOrDefault("totalControls", 0L),
            (Long) alertStats.getOrDefault("criticalAlerts", 0L)
        );
    }
    
    private LocalDateTime parseTimeOrDefault(String timeStr, LocalDateTime defaultValue) {
        if (timeStr == null || timeStr.isEmpty()) {
            return defaultValue;
        }
        try {
            return LocalDateTime.parse(timeStr, dateTimeFormatter);
        } catch (Exception e) {
            log.warn("解析时间字符串失败: {}, 使用默认值", timeStr);
            return defaultValue;
        }
    }
    
    private record PeriodStatistics(
        Long imagesCount,
        Long detectionsCount,
        Long alertsCount,
        Long devicesCount,
        Long criticalAlertsCount
    ) {}
}
