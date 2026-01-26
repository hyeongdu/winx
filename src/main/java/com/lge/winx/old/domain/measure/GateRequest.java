package com.lge.winx.old.domain.measure;

import com.lge.winx.old.domain.common.CommonGateRequestStatus;
import com.lge.winx.old.domain.user.User;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "gate_requests")
@Getter
@Setter
public class GateRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "measure_id", nullable = false)
    private Measure measure;

    @Column(name = "from_gate_code", nullable = false)
    private Integer fromGateCode;

    @Column(name = "to_gate_code", nullable = false)
    private Integer toGateCode;

    @Column(name = "request_round", nullable = false)
    private Integer requestRound = 1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_status_code", nullable = false)
    private CommonGateRequestStatus requestStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @Column(name = "submitted_date", nullable = false)
    private LocalDateTime submittedDate;

    @Column(name = "approved_date")
    private LocalDateTime approvedDate;

    @Column(name = "rejected_date")
    private LocalDateTime rejectedDate;

    @Column(name = "cancelled_date")
    private LocalDateTime cancelledDate;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "registered_date", nullable = false, updatable = false)
    private LocalDateTime registeredDate;

    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;

    @OneToMany(mappedBy = "gateRequest", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @OrderBy("approvalOrder ASC")
    private java.util.List<GateApprover> gateApprovers = new java.util.ArrayList<>();

    @PrePersist
    protected void onCreate() {
        registeredDate = LocalDateTime.now();
        if (submittedDate == null) {
            submittedDate = LocalDateTime.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
    }
}
