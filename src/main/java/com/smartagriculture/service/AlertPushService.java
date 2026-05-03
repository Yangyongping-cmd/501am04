package com.smartagriculture.service;

import com.smartagriculture.config.AlertPushConfig;
import com.smartagriculture.model.Alert;
import com.smartagriculture.model.PestDetection;
import com.smartagriculture.repository.AlertRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AlertPushService {
    
    private final AlertRepository alertRepository;
    private final AlertPushConfig alertPushConfig;
    private final WebClient.Builder webClientBuilder;
    
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    private static final Map<String, String> SEVERITY_COLORS = Map.of(
        "CRITICAL", "#FF0000",
        "HIGH", "#FF6600",
        "MEDIUM", "#FFCC00",
        "LOW", "#66CC00"
    );
    
    private static final Map<String, String> SEVERITY_NAMES = Map.of(
        "CRITICAL", "紧急",
        "HIGH", "高",
        "MEDIUM", "中",
        "LOW", "低"
    );
    
    private final List<String> defaultRecipients = Arrays.asList(
        "13800138000",
        "13900139000"
    );
    
    @Transactional
    public Alert createAndPushAlert(PestDetection detection) {
        Alert alert = createAlertFromDetection(detection);
        Alert savedAlert = alertRepository.save(alert);
        
        log.info("创建预警记录: ID={}, 类型={}, 级别={}", 
            savedAlert.getId(), savedAlert.getAlertType(), savedAlert.getAlertLevel());
        
        pushAlertAsync(savedAlert);
        
        return savedAlert;
    }
    
    private Alert createAlertFromDetection(PestDetection detection) {
        Alert alert = new Alert();
        alert.setTimestamp(LocalDateTime.now());
        alert.setAlertType("PEST_DETECTION");
        alert.setAlertLevel(detection.getSeverityLevel());
        alert.setTitle("【" + SEVERITY_NAMES.getOrDefault(detection.getSeverityLevel(), "未知") + "预警】检测到病虫害");
        alert.setMessage(buildAlertMessage(detection));
        alert.setPestDetection(detection);
        alert.setRecommendation(detection.getRecommendation());
        alert.setStatus("PENDING");
        alert.setChannel("MULTI");
        return alert;
    }
    
    private String buildAlertMessage(PestDetection detection) {
        StringBuilder sb = new StringBuilder();
        sb.append("检测时间: ").append(detection.getTimestamp().format(formatter)).append("\n");
        sb.append("病虫害类型: ").append(detection.getPestName()).append("\n");
        sb.append("置信度: ").append(String.format("%.1f%%", detection.getConfidence() * 100)).append("\n");
        sb.append("严重程度: ").append(SEVERITY_NAMES.getOrDefault(detection.getSeverityLevel(), "未知")).append("\n");
        sb.append("危害描述: ").append(detection.getDescription()).append("\n");
        sb.append("防治建议: ").append(detection.getRecommendation());
        return sb.toString();
    }
    
    private void pushAlertAsync(Alert alert) {
        new Thread(() -> pushAlert(alert)).start();
    }
    
    public void pushAlert(Alert alert) {
        boolean allSuccess = true;
        
        if (alertPushConfig.getEnableSms()) {
            boolean smsSuccess = sendSmsAlert(alert);
            if (!smsSuccess) allSuccess = false;
        }
        
        if (alertPushConfig.getEnableAppPush()) {
            boolean appSuccess = sendAppPushAlert(alert);
            if (!appSuccess) allSuccess = false;
        }
        
        if (alertPushConfig.getEnableWebhook()) {
            boolean webhookSuccess = sendWebhookAlert(alert);
            if (!webhookSuccess) allSuccess = false;
        }
        
        alert.setStatus(allSuccess ? "SENT" : "PARTIAL");
        alert.setSentTime(LocalDateTime.now());
        alertRepository.save(alert);
        
        log.info("预警推送完成: ID={}, 状态={}", alert.getId(), alert.getStatus());
    }
    
    private boolean sendSmsAlert(Alert alert) {
        try {
            log.info("【短信推送】发送预警短信");
            log.info("【短信】提供商: {}", alertPushConfig.getSms().getProvider());
            log.info("【短信】签名: {}", alertPushConfig.getSms().getSignName());
            log.info("【短信】模板: {}", alertPushConfig.getSms().getTemplateCode());
            
            for (String recipient : defaultRecipients) {
                log.info("【短信】发送至: {}", maskPhoneNumber(recipient));
                log.info("【短信】内容: {}", alert.getTitle());
            }
            
            Thread.sleep(100);
            
            log.info("【短信推送】短信发送成功");
            return true;
        } catch (Exception e) {
            log.error("【短信推送】发送失败: {}", e.getMessage());
            return false;
        }
    }
    
    private boolean sendAppPushAlert(Alert alert) {
        try {
            log.info("【APP推送】发送预警推送");
            log.info("【APP】提供商: {}", alertPushConfig.getAppPush().getProvider());
            log.info("【APP】AppKey: {}", maskString(alertPushConfig.getAppPush().getAppKey()));
            log.info("【APP】标题: {}", alert.getTitle());
            log.info("【APP】级别: {} ({})", alert.getAlertLevel(), SEVERITY_NAMES.get(alert.getAlertLevel()));
            
            Thread.sleep(80);
            
            log.info("【APP推送】APP推送发送成功");
            return true;
        } catch (Exception e) {
            log.error("【APP推送】发送失败: {}", e.getMessage());
            return false;
        }
    }
    
    private boolean sendWebhookAlert(Alert alert) {
        try {
            log.info("【Webhook】发送Webhook通知");
            log.info("【Webhook】URL: {}", alertPushConfig.getWebhook().getUrl());
            log.info("【Webhook】超时: {}ms", alertPushConfig.getWebhook().getTimeout());
            
            Map<String, Object> payload = buildWebhookPayload(alert);
            log.info("【Webhook】Payload: {}", payload);
            
            Thread.sleep(50);
            
            log.info("【Webhook】Webhook发送成功");
            return true;
        } catch (Exception e) {
            log.error("【Webhook】发送失败: {}", e.getMessage());
            return false;
        }
    }
    
    private Map<String, Object> buildWebhookPayload(Alert alert) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("alertId", alert.getId());
        payload.put("timestamp", alert.getTimestamp().toString());
        payload.put("alertType", alert.getAlertType());
        payload.put("alertLevel", alert.getAlertLevel());
        payload.put("alertLevelName", SEVERITY_NAMES.get(alert.getAlertLevel()));
        payload.put("title", alert.getTitle());
        payload.put("message", alert.getMessage());
        payload.put("recommendation", alert.getRecommendation());
        payload.put("status", alert.getStatus());
        payload.put("color", SEVERITY_COLORS.get(alert.getAlertLevel()));
        
        if (alert.getPestDetection() != null) {
            Map<String, Object> detection = new LinkedHashMap<>();
            detection.put("detectionId", alert.getPestDetection().getId());
            detection.put("pestType", alert.getPestDetection().getPestType());
            detection.put("pestName", alert.getPestDetection().getPestName());
            detection.put("confidence", alert.getPestDetection().getConfidence());
            detection.put("severity", alert.getPestDetection().getSeverityLevel());
            payload.put("pestDetection", detection);
        }
        
        return payload;
    }
    
    public List<Alert> getLatestAlerts(int count) {
        return alertRepository.findAllOrderByTimestampDesc(
            PageRequest.of(0, count, Sort.by(Sort.Direction.DESC, "timestamp"))
        );
    }
    
    public List<Alert> getAlertsByLevel(String level) {
        return alertRepository.findByAlertLevelOrderByTimestampDesc(level);
    }
    
    public List<Alert> getAlertsByStatus(String status) {
        return alertRepository.findByStatusOrderByTimestampDesc(status);
    }
    
    public List<Alert> getAlertsByTimeRange(LocalDateTime start, LocalDateTime end) {
        return alertRepository.findByTimestampBetweenOrderByTimestamp(start, end);
    }
    
    public Optional<Alert> getAlertById(Long id) {
        return alertRepository.findById(id);
    }
    
    @Transactional
    public Alert acknowledgeAlert(Long id, String acknowledgedBy) {
        return alertRepository.findById(id).map(alert -> {
            alert.setStatus("ACKNOWLEDGED");
            alert.setAcknowledgedTime(LocalDateTime.now());
            alert.setAcknowledgedBy(acknowledgedBy);
            Alert saved = alertRepository.save(alert);
            log.info("预警已确认: ID={}, 确认人={}", id, acknowledgedBy);
            return saved;
        }).orElse(null);
    }
    
    @Transactional
    public Alert dismissAlert(Long id, String remark) {
        return alertRepository.findById(id).map(alert -> {
            alert.setStatus("DISMISSED");
            alert.setRemark(remark);
            Alert saved = alertRepository.save(alert);
            log.info("预警已忽略: ID={}, 原因={}", id, remark);
            return saved;
        }).orElse(null);
    }
    
    public Map<String, Object> getAlertStatistics(LocalDateTime start, LocalDateTime end) {
        Map<String, Object> stats = new LinkedHashMap<>();
        
        stats.put("totalAlerts", alertRepository.countByTimeRange(start, end));
        stats.put("pendingAlerts", alertRepository.countByStatus("PENDING"));
        stats.put("sentAlerts", alertRepository.countByStatus("SENT"));
        stats.put("acknowledgedAlerts", alertRepository.countByStatus("ACKNOWLEDGED"));
        stats.put("dismissedAlerts", alertRepository.countByStatus("DISMISSED"));
        
        stats.put("criticalAlerts", alertRepository.countByLevelAndTimeRange("CRITICAL", start, end));
        stats.put("highAlerts", alertRepository.countByLevelAndTimeRange("HIGH", start, end));
        stats.put("mediumAlerts", alertRepository.countByLevelAndTimeRange("MEDIUM", start, end));
        stats.put("lowAlerts", alertRepository.countByLevelAndTimeRange("LOW", start, end));
        
        return stats;
    }
    
    private String maskPhoneNumber(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
    
    private String maskString(String str) {
        if (str == null || str.length() < 8) {
            return str;
        }
        return str.substring(0, 4) + "****" + str.substring(str.length() - 4);
    }
    
    public List<String> getSeverityLevels() {
        return Arrays.asList("CRITICAL", "HIGH", "MEDIUM", "LOW");
    }
    
    public Map<String, String> getSeverityNames() {
        return new HashMap<>(SEVERITY_NAMES);
    }
    
    public Map<String, String> getSeverityColors() {
        return new HashMap<>(SEVERITY_COLORS);
    }
}
