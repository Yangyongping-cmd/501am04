package com.smartagriculture.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.smartagriculture.model.Alert;
import com.smartagriculture.model.ImageData;
import com.smartagriculture.model.PestDetection;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class WebSocketService extends TextWebSocketHandler {
    
    private final Set<WebSocketSession> sessions = ConcurrentHashMap.newKeySet();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
    
    @PostConstruct
    public void init() {
        objectMapper.registerModule(new JavaTimeModule());
        
        scheduler.scheduleAtFixedRate(this::sendHeartbeat, 30, 30, TimeUnit.SECONDS);
    }
    
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        log.info("WebSocket连接建立: {}", session.getId());
        sendMessage(session, Map.of(
            "type", "WELCOME",
            "sessionId", session.getId(),
            "message", "连接成功",
            "timestamp", System.currentTimeMillis()
        ));
    }
    
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        log.info("WebSocket连接关闭: {}, 状态: {}", session.getId(), status);
    }
    
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        log.debug("收到WebSocket消息: {} - {}", session.getId(), message.getPayload());
        
        try {
            Map<String, Object> request = objectMapper.readValue(message.getPayload(), Map.class);
            String type = (String) request.get("type");
            
            if ("PING".equals(type)) {
                sendMessage(session, Map.of(
                    "type", "PONG",
                    "timestamp", System.currentTimeMillis()
                ));
            }
        } catch (Exception e) {
            log.error("处理WebSocket消息失败: {}", e.getMessage());
        }
    }
    
    private void sendMessage(WebSocketSession session, Map<String, Object> message) {
        try {
            if (session.isOpen()) {
                String json = objectMapper.writeValueAsString(message);
                session.sendMessage(new TextMessage(json));
            }
        } catch (IOException e) {
            log.error("发送WebSocket消息失败: {}", e.getMessage());
        }
    }
    
    private void broadcast(Map<String, Object> message) {
        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            log.error("序列化消息失败: {}", e.getMessage());
            return;
        }
        
        TextMessage textMessage = new TextMessage(json);
        
        for (WebSocketSession session : sessions) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(textMessage);
                }
            } catch (IOException e) {
                log.error("广播消息失败: {}", e.getMessage());
            }
        }
    }
    
    public void broadcastImageCapture(ImageData imageData) {
        broadcast(Map.of(
            "type", "IMAGE_CAPTURE",
            "data", Map.of(
                "id", imageData.getId(),
                "timestamp", imageData.getTimestamp(),
                "cameraId", imageData.getCameraId(),
                "width", imageData.getWidth(),
                "height", imageData.getHeight(),
                "hasPest", imageData.getHasPest(),
                "detectedPestType", imageData.getDetectedPestType(),
                "pestConfidence", imageData.getPestConfidence(),
                "location", imageData.getLocation()
            ),
            "timestamp", System.currentTimeMillis()
        ));
        log.debug("广播图像采集事件: ID={}", imageData.getId());
    }
    
    public void broadcastDetections(List<PestDetection> detections) {
        if (detections == null || detections.isEmpty()) {
            return;
        }
        
        broadcast(Map.of(
            "type", "PEST_DETECTION",
            "count", detections.size(),
            "data", detections.stream().map(d -> Map.of(
                "id", d.getId(),
                "timestamp", d.getTimestamp(),
                "pestType", d.getPestType(),
                "pestName", d.getPestName(),
                "confidence", d.getConfidence(),
                "severityLevel", d.getSeverityLevel(),
                "description", d.getDescription(),
                "recommendation", d.getRecommendation(),
                "status", d.getStatus(),
                "isConfirmed", d.getIsConfirmed()
            )).toList(),
            "timestamp", System.currentTimeMillis()
        ));
        log.info("广播病虫害检测事件: {} 个目标", detections.size());
    }
    
    public void broadcastAlert(Alert alert) {
        broadcast(Map.of(
            "type", "ALERT",
            "data", Map.of(
                "id", alert.getId(),
                "timestamp", alert.getTimestamp(),
                "alertType", alert.getAlertType(),
                "alertLevel", alert.getAlertLevel(),
                "title", alert.getTitle(),
                "message", alert.getMessage(),
                "recommendation", alert.getRecommendation(),
                "status", alert.getStatus(),
                "channel", alert.getChannel()
            ),
            "timestamp", System.currentTimeMillis()
        ));
        log.warn("广播预警事件: ID={}, 级别={}, 标题={}", 
            alert.getId(), alert.getAlertLevel(), alert.getTitle());
    }
    
    public void broadcastDeviceControl(com.smartagriculture.model.DeviceControl control) {
        broadcast(Map.of(
            "type", "DEVICE_CONTROL",
            "data", Map.of(
                "id", control.getId(),
                "timestamp", control.getTimestamp(),
                "deviceType", control.getDeviceType(),
                "deviceName", control.getDeviceName(),
                "deviceId", control.getDeviceId(),
                "action", control.getAction(),
                "duration", control.getDuration(),
                "dosage", control.getDosage(),
                "reason", control.getReason(),
                "triggerType", control.getTriggerType(),
                "status", control.getStatus()
            ),
            "timestamp", System.currentTimeMillis()
        ));
        log.info("广播设备控制事件: {} - {}", control.getDeviceName(), control.getAction());
    }
    
    private void sendHeartbeat() {
        if (sessions.isEmpty()) {
            return;
        }
        
        broadcast(Map.of(
            "type", "HEARTBEAT",
            "timestamp", System.currentTimeMillis(),
            "activeSessions", sessions.size()
        ));
        log.debug("发送心跳包，活跃连接数: {}", sessions.size());
    }
    
    public int getActiveSessionCount() {
        return sessions.size();
    }
    
    public Set<WebSocketSession> getActiveSessions() {
        return sessions;
    }
}
