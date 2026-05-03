package com.smartagriculture.repository;

import com.smartagriculture.model.PestDetection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PestDetectionRepository extends JpaRepository<PestDetection, Long> {
    
    List<PestDetection> findByPestTypeOrderByTimestampDesc(String pestType);
    
    List<PestDetection> findBySeverityLevelOrderByTimestampDesc(String severityLevel);
    
    List<PestDetection> findByStatusOrderByTimestampDesc(String status);
    
    List<PestDetection> findByTimestampBetweenOrderByTimestamp(LocalDateTime start, LocalDateTime end);
    
    List<PestDetection> findByIsConfirmedOrderByTimestampDesc(Boolean isConfirmed);
    
    @Query("SELECT p FROM PestDetection p WHERE p.confidence >= :threshold ORDER BY p.timestamp DESC")
    List<PestDetection> findByConfidenceGreaterThanEqual(@Param("threshold") Double threshold);
    
    @Query("SELECT p FROM PestDetection p WHERE p.timestamp BETWEEN :start AND :end ORDER BY p.timestamp DESC")
    List<PestDetection> findByTimeRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT p FROM PestDetection p WHERE p.severityLevel IN :levels AND p.timestamp BETWEEN :start AND :end ORDER BY p.timestamp DESC")
    List<PestDetection> findBySeverityInAndTimeRange(
        @Param("levels") List<String> levels,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(p) FROM PestDetection p WHERE p.timestamp BETWEEN :start AND :end")
    Long countByTimeRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(p) FROM PestDetection p WHERE p.severityLevel = :level AND p.timestamp BETWEEN :start AND :end")
    Long countBySeverityAndTimeRange(
        @Param("level") String level,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
    
    @Query("SELECT p.pestType, COUNT(p) FROM PestDetection p WHERE p.timestamp BETWEEN :start AND :end GROUP BY p.pestType ORDER BY COUNT(p) DESC")
    List<Object[]> countByPestTypeInTimeRange(
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
}
