package com.lge.winx.old.domain.common;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "common_oh_accounts")
@Getter
@Setter
public class CommonOhAccount {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    
    @Column(name = "oh_account_code", length = 50, unique = true, nullable = false)
    private String ohAccountCode;
    
    @Column(name = "account_number", length = 10)
    private String accountNumber;
    
    @Column(name = "oh_account_name", length = 200, nullable = false)
    private String ohAccountName;
    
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

