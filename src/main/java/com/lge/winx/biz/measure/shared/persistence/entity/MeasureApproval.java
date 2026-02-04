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
@Table(name = "measure_approval")
@Getter
@Setter
@NoArgsConstructor
public class MeasureApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_measure_id")
    private Long nodeMeasureId;

    @Column(name = "approval_type_code", length = 50)
    private String approvalTypeCode;

    @Column(name = "approval_status_code", length = 50)
    private String approvalStatusCode;

    /** 승인 요청 당시 Level 코드 (measure_level.code 참조) */
    @Column(name = "measure_level_code", length = 10, nullable = false)
    private String measureLevelCode;

    @Column(name = "requester_id", length = 255)
    private String requesterId;

    @Column(name = "request_date")
    private LocalDateTime requestDate;

    @Column(name = "approved_date")
    private LocalDateTime approvedDate;

    @Column(name = "rejected_date")
    private LocalDateTime rejectedDate;

    @Column(name = "request_cancelled_date")
    private LocalDateTime requestCancelledDate;

    @Column(name = "approval_cancelled_date")
    private LocalDateTime approvalCancelledDate;

    @Lob
    @Column(name = "comment")
    private String comment;

    /** 재승인 요청 횟수 */
    @Column(name = "request_count", nullable = false)
    private Integer requestCount;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
