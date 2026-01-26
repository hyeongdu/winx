package com.lge.winx.old.domain.audit;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Getter
@Setter
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "table_name", length = 100, nullable = false)
    private String tableName;

    @Column(name = "table_description", length = 200)
    private String tableDescription;

    @Column(name = "record_id", nullable = false)
    private Long recordId;

    @Column(name = "column_name", length = 100, nullable = false)
    private String columnName;

    @Column(name = "column_description", length = 200)
    private String columnDescription;

    @Column(name = "old_value", columnDefinition = "TEXT")
    private String oldValue;

    @Column(name = "new_value", columnDefinition = "TEXT")
    private String newValue;

    @Column(name = "operation_type", length = 20, nullable = false)
    private String operationType; // INSERT, UPDATE, DELETE

    @Column(name = "changed_by", length = 255)
    private String changedBy;

    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;

    @Column(name = "ip_address", length = 50)
    private String ipAddress;

    @Column(name = "user_agent", length = 500)
    private String userAgent;

    @PrePersist
    protected void onCreate() {
        if (changedAt == null) {
            changedAt = LocalDateTime.now();
        }
    }
}

