package com.lge.winx.old.feature.audit.repository;

import com.lge.winx.old.domain.audit.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // 특정 테이블의 특정 레코드 변경 이력 조회
    List<AuditLog> findByTableNameAndRecordIdOrderByChangedAtDesc(
            String tableName, Long recordId);

    // 특정 테이블의 변경 이력 조회 (페이징)
    Page<AuditLog> findByTableNameOrderByChangedAtDesc(
            String tableName, Pageable pageable);

    // 특정 사용자의 변경 이력 조회
    Page<AuditLog> findByChangedByOrderByChangedAtDesc(
            String changedBy, Pageable pageable);

    // 기간별 변경 이력 조회
    @Query("SELECT a FROM AuditLog a WHERE a.changedAt BETWEEN :startDate AND :endDate " +
           "ORDER BY a.changedAt DESC")
    Page<AuditLog> findByDateRange(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            Pageable pageable);

    // 특정 컬럼의 변경 이력 조회
    List<AuditLog> findByTableNameAndRecordIdAndColumnNameOrderByChangedAtDesc(
            String tableName, Long recordId, String columnName);
}

