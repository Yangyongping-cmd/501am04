package com.smartagriculture.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartagriculture.config.DeviceControlConfig;
import com.smartagriculture.model.Alert;
import com.smartagriculture.model.DeviceControl;
import com.smartagriculture.model.PestDetection;
import com.smartagriculture.repository.DeviceControlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.client.mqttv3.*;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeviceControlService {
    
    private final DeviceControlRepository deviceControlRepository;
    private final DeviceControlConfig deviceControlConfig;
    private final ObjectMapper objectMapper;
    
    private IMqttClient mqttClient;
    private boolean mqttConnected = false;
    
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private final Map<String, DeviceControl> activeControls = new ConcurrentHashMap<>();
    
    private static final String DEVICE_TYPE_IRRIGATION = "IRRIGATION";
    private static final String DEVICE_TYPE_SPRAYER = "SPRAYER";
    
    private static final String ACTION_START = "START";
    private static final String ACTION_STOP = "STOP";
    
    private static final Map<String, String> DEVICE_NAMES = Map.of(
        DEVICE_TYPE_IRRIGATION, "智能灌溉系统",
        DEVICE_TYPE_SPRAYER, "自动喷药系统"
    );
    
    @PostConstruct
    public void initialize() {
        initializeMqttClient();
    }
    
    @PreDestroy
    public void shutdown() {
        disconnectMqtt();
        scheduler.shutdown();
    }
    
    private void initializeMqttClient() {
        try {
            String broker = deviceControlConfig.getMqtt().getBroker();
            String clientId = deviceControlConfig.getMqtt().getClientId() + "_" + System.currentTimeMillis();
            
            log.info("正在连接MQTT Broker: {}", broker);
            
            mqttClient = new MqttClient(broker, clientId, new MemoryPersistence());
            
            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            options.setConnectionTimeout(deviceControlConfig.getMqtt().getConnectionTimeout());
            options.setKeepAliveInterval(deviceControlConfig.getMqtt().getKeepAliveInterval());
            options.setAutomaticReconnect(deviceControlConfig.getMqtt().getAutomaticReconnect());
            
            if (deviceControlConfig.getMqtt().getUsername() != null && !deviceControlConfig.getMqtt().getUsername().isEmpty()) {
                options.setUserName(deviceControlConfig.getMqtt().getUsername());
                options.setPassword(deviceControlConfig.getMqtt().getPassword().toCharArray());
            }
            
            mqttClient.setCallback(new MqttCallback() {
                @Override
                public void connectionLost(Throwable cause) {
                    log.warn("MQTT连接丢失: {}", cause.getMessage());
                    mqttConnected = false;
                }
                
                @Override
                public void messageArrived(String topic, MqttMessage message) throws Exception {
                    log.debug("收到MQTT消息 [{}]: {}", topic, new String(message.getPayload()));
                    handleDeviceMessage(topic, message);
                }
                
                @Override
                public void deliveryComplete(IMqttDeliveryToken token) {
                    log.debug("MQTT消息发送完成");
                }
            });
            
            mqttClient.connect(options);
            mqttConnected = true;
            
            subscribeToDeviceTopics();
            
            log.info("MQTT连接成功");
        } catch (MqttException e) {
            log.error("MQTT连接失败: {}", e.getMessage());
            log.warn("设备控制将以模拟模式运行");
            mqttConnected = false;
        }
    }
    
    private void subscribeToDeviceTopics() throws MqttException {
        if (!mqttConnected) return;
        
        String[] topics = {
            "/device/irrigation/status",
            "/device/sprayer/status",
            "/device/+/response"
        };
        
        for (String topic : topics) {
            mqttClient.subscribe(topic);
            log.info("订阅MQTT主题: {}", topic);
        }
    }
    
    private void disconnectMqtt() {
        try {
            if (mqttClient != null && mqttClient.isConnected()) {
                mqttClient.disconnect();
                log.info("MQTT连接已断开");
            }
        } catch (MqttException e) {
            log.error("断开MQTT连接失败: {}", e.getMessage());
        }
    }
    
    private void handleDeviceMessage(String topic, MqttMessage message) {
        try {
            String payload = new String(message.getPayload());
            log.info("设备消息 [{}]: {}", topic, payload);
            
            Map<String, Object> data = objectMapper.readValue(payload, Map.class);
            String deviceId = (String) data.get("deviceId");
            String status = (String) data.get("status");
            
            if ("COMPLETED".equals(status) || "STOPPED".equals(status)) {
                DeviceControl control = activeControls.remove(deviceId);
                if (control != null) {
                    updateControlStatus(control, "COMPLETED", null);
                }
            }
        } catch (Exception e) {
            log.error("处理设备消息失败: {}", e.getMessage());
        }
    }
    
    @Transactional
    public DeviceControl startIrrigation(int durationSeconds, String reason, String triggerType) {
        return startDevice(DEVICE_TYPE_IRRIGATION, durationSeconds, reason, triggerType, null, null);
    }
    
    @Transactional
    public DeviceControl startSprayer(int durationSeconds, Double dosage, String reason, String triggerType, PestDetection detection) {
        return startDevice(DEVICE_TYPE_SPRAYER, durationSeconds, reason, triggerType, dosage, detection);
    }
    
    private DeviceControl startDevice(String deviceType, int durationSeconds, String reason, 
                                       String triggerType, Double dosage, PestDetection detection) {
        String deviceId = deviceType + "_" + System.currentTimeMillis();
        
        DeviceControl control = new DeviceControl();
        control.setTimestamp(LocalDateTime.now());
        control.setDeviceType(deviceType);
        control.setDeviceId(deviceId);
        control.setDeviceName(DEVICE_NAMES.get(deviceType));
        control.setAction(ACTION_START);
        control.setDuration(durationSeconds);
        control.setDosage(dosage);
        control.setReason(reason);
        control.setTriggerType(triggerType);
        control.setTriggeredByDetection(detection);
        control.setStatus("PENDING");
        
        DeviceControl savedControl = deviceControlRepository.save(control);
        
        log.info("创建设备控制记录: 类型={}, 设备ID={}, 时长={}秒", deviceType, deviceId, durationSeconds);
        
        CompletableFuture.runAsync(() -> executeDeviceControl(savedControl));
        
        return savedControl;
    }
    
    private void executeDeviceControl(DeviceControl control) {
        try {
            updateControlStatus(control, "EXECUTING", null);
            
            String topic = getMqttTopic(control.getDeviceType());
            Map<String, Object> command = buildCommand(control);
            
            log.info("发送设备控制命令: 主题={}, 命令={}", topic, command);
            
            if (mqttConnected) {
                String payload = objectMapper.writeValueAsString(command);
                MqttMessage message = new MqttMessage(payload.getBytes());
                message.setQos(1);
                mqttClient.publish(topic, message);
                log.info("MQTT命令已发送");
            } else {
                log.warn("MQTT未连接，使用模拟模式执行");
                simulateDeviceExecution(control);
            }
            
            scheduleStopCommand(control);
            
            activeControls.put(control.getDeviceId(), control);
            
        } catch (Exception e) {
            log.error("设备控制执行失败: {}", e.getMessage());
            updateControlStatus(control, "FAILED", e.getMessage());
        }
    }
    
    private void simulateDeviceExecution(DeviceControl control) {
        log.info("【模拟】{} 已启动", control.getDeviceName());
        log.info("【模拟】预计运行时长: {} 秒", control.getDuration());
        if (control.getDosage() != null) {
            log.info("【模拟】预计药剂用量: {} L", control.getDosage());
        }
    }
    
    private void scheduleStopCommand(DeviceControl control) {
        scheduler.schedule(() -> {
            try {
                log.info("设备运行时长已到，发送停止命令: {}", control.getDeviceId());
                
                if (mqttConnected) {
                    String topic = getMqttTopic(control.getDeviceType());
                    Map<String, Object> stopCommand = new HashMap<>();
                    stopCommand.put("deviceId", control.getDeviceId());
                    stopCommand.put("action", ACTION_STOP);
                    stopCommand.put("timestamp", System.currentTimeMillis());
                    
                    String payload = objectMapper.writeValueAsString(stopCommand);
                    MqttMessage message = new MqttMessage(payload.getBytes());
                    message.setQos(1);
                    mqttClient.publish(topic, message);
                } else {
                    log.info("【模拟】{} 已停止", control.getDeviceName());
                }
                
                activeControls.remove(control.getDeviceId());
                updateControlStatus(control, "COMPLETED", null);
                
            } catch (Exception e) {
                log.error("发送停止命令失败: {}", e.getMessage());
            }
        }, control.getDuration(), TimeUnit.SECONDS);
    }
    
    private String getMqttTopic(String deviceType) {
        if (DEVICE_TYPE_IRRIGATION.equals(deviceType)) {
            return deviceControlConfig.getIrrigation().getTopic();
        } else {
            return deviceControlConfig.getSprayer().getTopic();
        }
    }
    
    private Map<String, Object> buildCommand(DeviceControl control) {
        Map<String, Object> command = new LinkedHashMap<>();
        command.put("deviceId", control.getDeviceId());
        command.put("deviceType", control.getDeviceType());
        command.put("action", control.getAction());
        command.put("duration", control.getDuration());
        command.put("dosage", control.getDosage());
        command.put("reason", control.getReason());
        command.put("triggerType", control.getTriggerType());
        command.put("timestamp", System.currentTimeMillis());
        
        if (control.getTriggeredByDetection() != null) {
            Map<String, Object> detectionInfo = new HashMap<>();
            detectionInfo.put("detectionId", control.getTriggeredByDetection().getId());
            detectionInfo.put("pestType", control.getTriggeredByDetection().getPestType());
            detectionInfo.put("pestName", control.getTriggeredByDetection().getPestName());
            detectionInfo.put("confidence", control.getTriggeredByDetection().getConfidence());
            command.put("triggeredBy", detectionInfo);
        }
        
        return command;
    }
    
    @Transactional
    public void updateControlStatus(DeviceControl control, String status, String errorMessage) {
        deviceControlRepository.findById(control.getId()).ifPresent(c -> {
            c.setStatus(status);
            if ("EXECUTING".equals(status)) {
                c.setExecutedTime(LocalDateTime.now());
            } else if ("COMPLETED".equals(status) || "FAILED".equals(status)) {
                c.setCompletedTime(LocalDateTime.now());
            }
            if (errorMessage != null) {
                c.setErrorMessage(errorMessage);
            }
            deviceControlRepository.save(c);
            log.info("设备控制状态更新: ID={}, 状态={}", c.getId(), status);
        });
    }
    
    @Transactional
    public DeviceControl triggerSprayerForPest(PestDetection detection, Alert alert) {
        String severity = detection.getSeverityLevel();
        int duration;
        double dosage;
        String reason;
        
        switch (severity) {
            case "CRITICAL":
                duration = 120;
                dosage = 5.0;
                reason = String.format("紧急病虫害预警: %s (置信度: %.1f%%)", 
                    detection.getPestName(), detection.getConfidence() * 100);
                break;
            case "HIGH":
                duration = 90;
                dosage = 3.5;
                reason = String.format("高风险病虫害: %s (置信度: %.1f%%)", 
                    detection.getPestName(), detection.getConfidence() * 100);
                break;
            case "MEDIUM":
                duration = 60;
                dosage = 2.5;
                reason = String.format("中等风险病虫害: %s (置信度: %.1f%%)", 
                    detection.getPestName(), detection.getConfidence() * 100);
                break;
            default:
                duration = 30;
                dosage = 1.5;
                reason = String.format("低风险病虫害: %s (置信度: %.1f%%)", 
                    detection.getPestName(), detection.getConfidence() * 100);
        }
        
        log.warn("自动触发喷药系统: 严重程度={}, 时长={}秒, 剂量={}L", severity, duration, dosage);
        
        DeviceControl control = startSprayer(duration, dosage, reason, "AUTO", detection);
        control.setTriggeredByAlert(alert);
        return deviceControlRepository.save(control);
    }
    
    public List<DeviceControl> getLatestControls(int count) {
        return deviceControlRepository.findAllOrderByTimestampDesc(
            PageRequest.of(0, count, Sort.by(Sort.Direction.DESC, "timestamp"))
        );
    }
    
    public List<DeviceControl> getControlsByDeviceType(String deviceType) {
        return deviceControlRepository.findByDeviceTypeOrderByTimestampDesc(deviceType);
    }
    
    public List<DeviceControl> getControlsByStatus(String status) {
        return deviceControlRepository.findByStatusOrderByTimestampDesc(status);
    }
    
    public List<DeviceControl> getControlsByTimeRange(LocalDateTime start, LocalDateTime end) {
        return deviceControlRepository.findByTimestampBetweenOrderByTimestamp(start, end);
    }
    
    public Optional<DeviceControl> getControlById(Long id) {
        return deviceControlRepository.findById(id);
    }
    
    public Map<String, Object> getDeviceStatistics(LocalDateTime start, LocalDateTime end) {
        Map<String, Object> stats = new LinkedHashMap<>();
        
        stats.put("totalControls", deviceControlRepository.countByTimeRange(start, end));
        stats.put("irrigationCount", deviceControlRepository.countByDeviceTypeAndTimeRange(
            DEVICE_TYPE_IRRIGATION, start, end));
        stats.put("sprayerCount", deviceControlRepository.countByDeviceTypeAndTimeRange(
            DEVICE_TYPE_SPRAYER, start, end));
        
        Integer irrigationDuration = deviceControlRepository.sumDurationByDeviceTypeAndTimeRange(
            DEVICE_TYPE_IRRIGATION, start, end);
        Integer sprayerDuration = deviceControlRepository.sumDurationByDeviceTypeAndTimeRange(
            DEVICE_TYPE_SPRAYER, start, end);
        
        stats.put("totalIrrigationDuration", irrigationDuration != null ? irrigationDuration : 0);
        stats.put("totalSprayerDuration", sprayerDuration != null ? sprayerDuration : 0);
        
        if (irrigationDuration != null) {
            double waterUsage = irrigationDuration / 60.0 * deviceControlConfig.getIrrigation().getFlowRate();
            stats.put("estimatedWaterUsage", Math.round(waterUsage * 10.0) / 10.0);
            stats.put("waterUnit", "L");
        }
        
        stats.put("activeControls", new ArrayList<>(activeControls.values()));
        
        return stats;
    }
    
    public boolean isMqttConnected() {
        return mqttConnected;
    }
    
    public List<String> getDeviceTypes() {
        return Arrays.asList(DEVICE_TYPE_IRRIGATION, DEVICE_TYPE_SPRAYER);
    }
    
    public Map<String, String> getDeviceNames() {
        return new HashMap<>(DEVICE_NAMES);
    }
}
