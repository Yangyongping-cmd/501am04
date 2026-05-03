package com.smartagriculture.repository;

import com.smartagriculture.model.DeviceControl;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface DeviceControlRepository extends JpaRepository<DeviceControl, Long> {
    
    List<DeviceControl> findByDeviceTypeOrderByTimestampDesc(String deviceType);
    
    List<DeviceControl> findByDeviceIdOrderByTimestampDesc(String deviceId);
    
    List<DeviceControl> findByStatusOrderByTimestampDesc(String status);
    
    List<DeviceControl> findByTimestampBetweenOrderByTimestamp(LocalDateTime start, LocalDateTime end);
    
    List<DeviceControl> findByTriggerTypeOrderByTimestampDesc(String triggerType);
    
    @Query("SELECT d FROM DeviceControl d WHERE d.deviceType = :type AND d.timestamp BETWEEN :start AND :end ORDER BY d.timestamp DESC")
    List<DeviceControl> findByDeviceTypeAndTimeRange(
        @Param("type") String type,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
    
    @Query("SELECT d FROM DeviceControl d WHERE d.status = :status AND d.timestamp BETWEEN :start AND :end ORDER BY d.timestamp DESC")
    List<DeviceControl> findByStatusAndTimeRange(
        @Param("status") String status,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(d) FROM DeviceControl d WHERE d.timestamp BETWEEN :start AND :end")
    Long countByTimeRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(d) FROM DeviceControl d WHERE d.deviceType = :type AND d.timestamp BETWEEN :start AND :end")
    Long countByDeviceTypeAndTimeRange(
        @Param("type") String type,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
    
    @Query("SELECT SUM(d.duration) FROM DeviceControl d WHERE d.deviceType = :type AND d.status = 'COMPLETED' AND d.timestamp BETWEEN :start AND :end")
    Integer sumDurationByDeviceTypeAndTimeRange(
        @Param("type") String type,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
    
    @Query("SELECT d FROM DeviceControl d ORDER BY d.timestamp DESC")
    List<DeviceControl> findAllOrderByTimestampDesc(org.springframework.data.domain.Pageable pageable);
}
