package com.lge.winx.old.domain.common;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "common_measure_status")
@Getter
@Setter
public class CommonMeasureStatus {
    
    @Id
    @Column(name = "status_code")
    private Integer statusCode;
    
    @Column(name = "levelup_action_name", length = 50, nullable = false)
    private String levelupActionName;
    
    @Column(name = "gate_level_name", length = 10)
    private String gateLevelName;
    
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

