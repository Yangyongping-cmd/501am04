package com.smartagriculture.repository;

import com.smartagriculture.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AlertRepository extends JpaRepository<Alert, Long> {
    
    List<Alert> findByAlertTypeOrderByTimestampDesc(String alertType);
    
    List<Alert> findByAlertLevelOrderByTimestampDesc(String alertLevel);
    
    List<Alert> findByStatusOrderByTimestampDesc(String status);
    
    List<Alert> findByTimestampBetweenOrderByTimestamp(LocalDateTime start, LocalDateTime end);
    
    List<Alert> findByRecipientOrderByTimestampDesc(String recipient);
    
    List<Alert> findByChannelOrderByTimestampDesc(String channel);
    
    @Query("SELECT a FROM Alert a WHERE a.alertLevel IN :levels ORDER BY a.timestamp DESC")
    List<Alert> findByAlertLevelIn(@Param("levels") List<String> levels);
    
    @Query("SELECT a FROM Alert a WHERE a.status = :status AND a.timestamp BETWEEN :start AND :end ORDER BY a.timestamp DESC")
    List<Alert> findByStatusAndTimeRange(
        @Param("status") String status,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(a) FROM Alert a WHERE a.timestamp BETWEEN :start AND :end")
    Long countByTimeRange(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
    
    @Query("SELECT COUNT(a) FROM Alert a WHERE a.status = :status")
    Long countByStatus(@Param("status") String status);
    
    @Query("SELECT COUNT(a) FROM Alert a WHERE a.alertLevel = :level AND a.timestamp BETWEEN :start AND :end")
    Long countByLevelAndTimeRange(
        @Param("level") String level,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end);
    
    @Query("SELECT a FROM Alert a ORDER BY a.timestamp DESC")
    List<Alert> findAllOrderByTimestampDesc(org.springframework.data.domain.Pageable pageable);
}
