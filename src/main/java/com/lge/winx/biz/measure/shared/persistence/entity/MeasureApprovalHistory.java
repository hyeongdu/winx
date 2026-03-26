package com.lge.winx.biz.measure.shared.persistence.entity;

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
@Table(name = "measure_approval_history")
@Getter
@Setter
@NoArgsConstructor
public class MeasureApprovalHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_measure_id")
    private Long nodeMeasureId;

    @Column(name = "measure_level_code", length = 10, nullable = false)
    private String measureLevelCode;

    @Column(name = "measure_approval_id")
    private Long measureApprovalId;

    @Column(name = "measure_approver_id")
    private Long measureApproverId;

    @Column(name = "approval_type_code", length = 50)
    private String approvalTypeCode;

    @Column(name = "approval_log_type_code", length = 50)
    private String approvalLogTypeCode;

    @Lob
    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;
}
