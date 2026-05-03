package com.smartagriculture.service;

import com.smartagriculture.config.EdgeNodeConfig;
import com.smartagriculture.model.SensorData;
import com.smartagriculture.repository.SensorDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
public class SensorDataService {
    
    private final SensorDataRepository sensorDataRepository;
    private final EdgeNodeConfig edgeNodeConfig;
    
    private static final List<String> SENSOR_TYPES = Arrays.asList(
        "TEMPERATURE", "HUMIDITY", "SOIL_MOISTURE", "LIGHT_INTENSITY",
        "CO2_LEVEL", "PH_VALUE", "WIND_SPEED", "RAINFALL"
    );
    
    private static final Map<String, Double> SENSOR_MIN = Map.of(
        "TEMPERATURE", 5.0,
        "HUMIDITY", 20.0,
        "SOIL_MOISTURE", 10.0,
        "LIGHT_INTENSITY", 0.0,
        "CO2_LEVEL", 300.0,
        "PH_VALUE", 5.0,
        "WIND_SPEED", 0.0,
        "RAINFALL", 0.0
    );
    
    private static final Map<String, Double> SENSOR_MAX = Map.of(
        "TEMPERATURE", 45.0,
        "HUMIDITY", 95.0,
        "SOIL_MOISTURE", 80.0,
        "LIGHT_INTENSITY", 100000.0,
        "CO2_LEVEL", 2000.0,
        "PH_VALUE", 8.0,
        "WIND_SPEED", 30.0,
        "RAINFALL", 50.0
    );
    
    private static final Map<String, String> SENSOR_UNITS = Map.of(
        "TEMPERATURE", "°C",
        "HUMIDITY", "%",
        "SOIL_MOISTURE", "%",
        "LIGHT_INTENSITY", "lux",
        "CO2_LEVEL", "ppm",
        "PH_VALUE", "pH",
        "WIND_SPEED", "m/s",
        "RAINFALL", "mm"
    );
    
    private final Map<String, Double> lastSensorValues = new HashMap<>();
    
    @Transactional
    public SensorData collectSensorData(String sensorType) {
        Double lastValue = lastSensorValues.getOrDefault(sensorType, (SENSOR_MIN.get(sensorType) + SENSOR_MAX.get(sensorType)) / 2);
        
        Double min = SENSOR_MIN.get(sensorType);
        Double max = SENSOR_MAX.get(sensorType);
        Double variation = (max - min) * 0.1;
        
        Double newValue = lastValue + (ThreadLocalRandom.current().nextDouble() - 0.5) * variation;
        newValue = Math.max(min, Math.min(max, newValue));
        
        lastSensorValues.put(sensorType, newValue);
        
        SensorData sensorData = new SensorData();
        sensorData.setTimestamp(LocalDateTime.now());
        sensorData.setSensorType(sensorType);
        sensorData.setValue(Math.round(newValue * 100.0) / 100.0);
        sensorData.setUnit(SENSOR_UNITS.get(sensorType));
        sensorData.setLocation(edgeNodeConfig.getName());
        sensorData.setDeviceId(edgeNodeConfig.getId());
        sensorData.setLatitude(edgeNodeConfig.getLocation().getLatitude());
        sensorData.setLongitude(edgeNodeConfig.getLocation().getLongitude());
        
        SensorData saved = sensorDataRepository.save(sensorData);
        log.debug("传感器数据已采集: {} = {}{}", sensorType, saved.getValue(), saved.getUnit());
        return saved;
    }
    
    @Transactional
    public List<SensorData> collectAllSensorData() {
        List<SensorData> collectedData = new ArrayList<>();
        for (String sensorType : SENSOR_TYPES) {
            collectedData.add(collectSensorData(sensorType));
        }
        log.info("完成所有传感器数据采集，共 {} 项", collectedData.size());
        return collectedData;
    }
    
    public List<SensorData> getLatestSensorData(int count) {
        return sensorDataRepository.findAll(
            PageRequest.of(0, count, Sort.by(Sort.Direction.DESC, "timestamp"))
        ).getContent();
    }
    
    public List<SensorData> getLatestBySensorType(String sensorType, int count) {
        return sensorDataRepository.findLatestBySensorType(
            sensorType,
            PageRequest.of(0, count, Sort.by(Sort.Direction.DESC, "timestamp"))
        );
    }
    
    public List<SensorData> getSensorDataByTimeRange(LocalDateTime start, LocalDateTime end) {
        return sensorDataRepository.findByTimestampBetweenOrderByTimestamp(start, end);
    }
    
    public Map<String, Object> getSensorStatistics(String sensorType, LocalDateTime start, LocalDateTime end) {
        Map<String, Object> stats = new HashMap<>();
        stats.put("sensorType", sensorType);
        stats.put("timeRange", Map.of("start", start, "end", end));
        
        Double avg = sensorDataRepository.findAverageValueByTypeAndTimeRange(sensorType, start, end);
        Double max = sensorDataRepository.findMaxValueByTypeAndTimeRange(sensorType, start, end);
        Double min = sensorDataRepository.findMinValueByTypeAndTimeRange(sensorType, start, end);
        
        stats.put("average", avg != null ? Math.round(avg * 100.0) / 100.0 : null);
        stats.put("maximum", max != null ? Math.round(max * 100.0) / 100.0 : null);
        stats.put("minimum", min != null ? Math.round(min * 100.0) / 100.0 : null);
        stats.put("unit", SENSOR_UNITS.get(sensorType));
        
        return stats;
    }
    
    public List<String> getAllSensorTypes() {
        return new ArrayList<>(SENSOR_TYPES);
    }
    
    public Map<String, String> getSensorUnits() {
        return new HashMap<>(SENSOR_UNITS);
    }
}
