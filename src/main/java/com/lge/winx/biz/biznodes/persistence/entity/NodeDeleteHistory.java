package com.lge.winx.biz.biznodes.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "node_delete_history")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class NodeDeleteHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "is_rollback", nullable = false)
    private Boolean isRollback;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "rollback_id", length = 255)
    private String rollbackId;

    @Column(name = "rollback_dtm")
    private LocalDateTime rollbackDtm;

    private NodeDeleteHistory(Long nodeBusinessId, String regId, LocalDateTime regDtm) {
        this.nodeBusinessId = nodeBusinessId;
        this.isRollback = false;
        this.regId = regId;
        this.regDtm = regDtm;
    }

    public static NodeDeleteHistory create(Long nodeBusinessId, String regId, LocalDateTime regDtm) {
        return new NodeDeleteHistory(nodeBusinessId, regId, regDtm);
    }

    public void markRollback(String rollbackId, LocalDateTime rollbackDtm) {
        this.isRollback = true;
        this.rollbackId = rollbackId;
        this.rollbackDtm = rollbackDtm;
    }
}
