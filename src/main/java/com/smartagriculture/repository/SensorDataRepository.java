package com.smartagriculture.repository;

import com.smartagriculture.model.SensorData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SensorDataRepository extends JpaRepository<SensorData, Long> {
    
    List<SensorData> findBySensorTypeOrderByTimestampDesc(String sensorType);
    
    List<SensorData> findByTimestampBetweenOrderByTimestamp(LocalDateTime start, LocalDateTime end);
    
    List<SensorData> findBySensorTypeAndTimestampBetweenOrderByTimestamp(
        String sensorType, LocalDateTime start, LocalDateTime end);
    
    @Query("SELECT s FROM SensorData s WHERE s.sensorType = :type ORDER BY s.timestamp DESC")
    List<SensorData> findLatestBySensorType(@Param("type") String type, org.springframework.data.domain.Pageable pageable);
    
    @Query("SELECT AVG(s.value) FROM SensorData s WHERE s.sensorType = :type AND s.timestamp BETWEEN :start AND :end")
    Double findAverageValueByTypeAndTimeRange(
        @Param("type") String type, 
        @Param("start") LocalDateTime start, 
        @Param("end") LocalDateTime end);
    
    @Query("SELECT MAX(s.value) FROM SensorData s WHERE s.sensorType = :type AND s.timestamp BETWEEN :start AND :end")
    Double findMaxValueByTypeAndTimeRange(
        @Param("type") String type, 
        @Param("start") LocalDateTime start, 
        @Param("end") LocalDateTime end);
    
    @Query("SELECT MIN(s.value) FROM SensorData s WHERE s.sensorType = :type AND s.timestamp BETWEEN :start AND :end")
    Double findMinValueByTypeAndTimeRange(
        @Param("type") String type, 
        @Param("start") LocalDateTime start, 
        @Param("end") LocalDateTime end);
}
