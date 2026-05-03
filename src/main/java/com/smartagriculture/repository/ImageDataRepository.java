package com.smartagriculture.repository;

import com.smartagriculture.model.ImageData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ImageDataRepository extends JpaRepository<ImageData, Long> {
    
    List<ImageData> findByCameraIdOrderByTimestampDesc(String cameraId);
    
    List<ImageData> findByHasPestOrderByTimestampDesc(Boolean hasPest);
    
    List<ImageData> findByTimestampBetweenOrderByTimestamp(LocalDateTime start, LocalDateTime end);
    
    List<ImageData> findByHasPestAndTimestampBetweenOrderByTimestampDesc(
        Boolean hasPest, LocalDateTime start, LocalDateTime end);
    
    @Query("SELECT i FROM ImageData i WHERE i.cameraId = :cameraId ORDER BY i.timestamp DESC")
    List<ImageData> findLatestByCameraId(@Param("cameraId") String cameraId, org.springframework.data.domain.Pageable pageable);
    
    @Query("SELECT i FROM ImageData i ORDER BY i.timestamp DESC")
    List<ImageData> findAllOrderByTimestampDesc(org.springframework.data.domain.Pageable pageable);
    
    Optional<ImageData> findTopByOrderByTimestampDesc();
    
    Long countByHasPest(Boolean hasPest);
    
    @Query("SELECT COUNT(i) FROM ImageData i WHERE i.timestamp BETWEEN :start AND :end")
    Long countByTimeRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(i) FROM ImageData i WHERE i.hasPest = true AND i.timestamp BETWEEN :start AND :end")
    Long countPestDetectedByTimeRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
