package com.lge.winx.old.feature.audit;

import com.lge.winx.old.domain.audit.AuditLog;
import com.lge.winx.old.feature.audit.dto.AuditLogDto;
import com.lge.winx.old.feature.audit.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    /**
     * 특정 레코드의 변경 이력 조회
     */
    public List<AuditLogDto> getRecordHistory(String tableName, Long recordId) {
        List<AuditLog> logs = auditLogRepository
                .findByTableNameAndRecordIdOrderByChangedAtDesc(tableName, recordId);

        return logs.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * 특정 테이블의 변경 이력 조회 (페이징)
     */
    public Page<AuditLogDto> getTableHistory(String tableName, Pageable pageable) {
        return auditLogRepository.findByTableNameOrderByChangedAtDesc(tableName, pageable)
                .map(this::convertToDto);
    }

    /**
     * 특정 사용자의 변경 이력 조회
     */
    public Page<AuditLogDto> getUserHistory(String changedBy, Pageable pageable) {
        return auditLogRepository.findByChangedByOrderByChangedAtDesc(changedBy, pageable)
                .map(this::convertToDto);
    }

    /**
     * 기간별 변경 이력 조회
     */
    public Page<AuditLogDto> getDateRangeHistory(LocalDateTime startDate, LocalDateTime endDate, Pageable pageable) {
        return auditLogRepository.findByDateRange(startDate, endDate, pageable)
                .map(this::convertToDto);
    }

    /**
     * 특정 컬럼의 변경 이력 조회
     */
    public List<AuditLogDto> getColumnHistory(String tableName, Long recordId, String columnName) {
        List<AuditLog> logs = auditLogRepository
                .findByTableNameAndRecordIdAndColumnNameOrderByChangedAtDesc(tableName, recordId, columnName);

        return logs.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    /**
     * 모든 audit log 삭제
     */
    public void deleteAll() {
        auditLogRepository.deleteAll();
    }

    /**
     * AuditLog 엔티티를 DTO로 변환
     */
    private AuditLogDto convertToDto(AuditLog log) {
        AuditLogDto dto = new AuditLogDto();
        dto.setId(log.getId());
        dto.setTableName(log.getTableName());
        dto.setTableDescription(log.getTableDescription());
        dto.setRecordId(log.getRecordId());
        dto.setColumnName(log.getColumnName());
        dto.setColumnDescription(log.getColumnDescription());
        dto.setOldValue(log.getOldValue());
        dto.setNewValue(log.getNewValue());
        dto.setOperationType(log.getOperationType());
        dto.setChangedBy(log.getChangedBy());
        dto.setChangedAt(log.getChangedAt());
        dto.setIpAddress(log.getIpAddress());
        dto.setUserAgent(log.getUserAgent());
        return dto;
    }
}

