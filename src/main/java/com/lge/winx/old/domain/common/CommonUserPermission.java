package com.lge.winx.old.domain.common;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "common_user_permissions")
@Getter
@Setter
public class CommonUserPermission {
    
    @Id
    @Column(name = "permission_code")
    private Integer permissionCode;
    
    @Column(name = "permission_name", length = 50, nullable = false)
    private String permissionName;
    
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

