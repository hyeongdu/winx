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
@Table(name = "measure_owner_transfer_approval")
@Getter
@Setter
@NoArgsConstructor
public class MeasureOwnerTransferApproval {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "measure_approval_id")
    private Long measureApprovalId;

    @Column(name = "from_owner_id")
    private Long fromOwnerId;

    @Column(name = "to_owner_id")
    private Long toOwnerId;

    @Lob
    @Column(name = "transfer_reason")
    private String transferReason;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
