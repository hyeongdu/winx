package com.lge.winx.old.domain.common;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "common_gate_approver_status")
@Getter
@Setter
public class CommonGateApproverStatus {
    
    @Id
    @Column(name = "status_code")
    private Integer statusCode;
    
    @Column(name = "status_name", length = 50, nullable = false)
    private String statusName;
    
    @Column(name = "description", length = 200)
    private String description;
    
    @Column(name = "registered_date", nullable = false, updatable = false)
    private LocalDateTime registeredDate;
    
    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;
    
    @PrePersist
    protected void onCreate() {
        registeredDate = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
    }
}

