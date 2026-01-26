package com.lge.winx.old.feature.audit.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AuditLogDto {
    private Long id;
    private String tableName;
    private String tableDescription;
    private Long recordId;
    private String columnName;
    private String columnDescription;
    private String oldValue;
    private String newValue;
    private String operationType;
    private String changedBy;
    private LocalDateTime changedAt;
    private String ipAddress;
    private String userAgent;
}

