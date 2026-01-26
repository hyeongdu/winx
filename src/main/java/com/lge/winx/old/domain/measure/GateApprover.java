package com.lge.winx.old.domain.measure;

import com.lge.winx.old.domain.common.CommonUserPermission;
import com.lge.winx.old.domain.common.CommonGateApproverStatus;
import com.lge.winx.old.domain.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "gate_approvers")
@Getter
@Setter
public class GateApprover {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gate_request_id", nullable = false)
    private GateRequest gateRequest;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_id", nullable = false)
    private User approver;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approver_type_id", nullable = false, referencedColumnName = "permission_code")
    private CommonUserPermission approverType;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "approval_status_code", nullable = false)
    private CommonGateApproverStatus approvalStatus;
    
    @Column(name = "approval_order", nullable = false)
    private Integer approvalOrder = 1;
    
    @Column(name = "requested_date")
    private LocalDateTime requestedDate;
    
    @Column(name = "approved_date")
    private LocalDateTime approvedDate;
    
    @Column(name = "rejected_date")
    private LocalDateTime rejectedDate;
    
    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;
    
    @Column(name = "registered_date", nullable = false, updatable = false)
    private LocalDateTime registeredDate;
    
    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;
    
    @PrePersist
    protected void onCreate() {
        registeredDate = LocalDateTime.now();
        if (requestedDate == null) {
            requestedDate = LocalDateTime.now();
        }
    }
    
    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
    }
}

