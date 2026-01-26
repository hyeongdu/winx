package com.lge.winx.old.domain.common;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "common_yoy_profit_improvement")
@Getter
@Setter
public class CommonYoyProfitImprovement {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @Column(name = "improvement_code", length = 50, unique = true, nullable = false)
    private String improvementCode;
    
    @Column(name = "improvement_name", length = 200, nullable = false)
    private String improvementName;
    
    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;
    
    @Column(name = "use_yn", nullable = false)
    private Boolean useYn = true;
    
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

