package com.lge.winx.biz.measure.approval.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "measure_approver")
@Getter
@Setter
@NoArgsConstructor
public class MeasureApprover {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "measure_approval_id")
    private Long measureApprovalId;

    @Column(name = "approver_id")
    private Long approverId;

    @Column(name = "actual_approver_id")
    private Long actualApproverId;

    @Column(name = "approval_approver_status_code", length = 50)
    private String approvalApproverStatusCode;

    @Column(name = "approval_order")
    private Integer approvalOrder;

    @Column(name = "requested_date")
    private LocalDateTime requestedDate;

    @Column(name = "approved_date")
    private LocalDateTime approvedDate;

    @Column(name = "rejected_date")
    private LocalDateTime rejectedDate;

    @Column(name = "approval_cancelled_date")
    private LocalDateTime approvalCancelledDate;

    @Lob
    @Column(name = "comment")
    private String comment;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
