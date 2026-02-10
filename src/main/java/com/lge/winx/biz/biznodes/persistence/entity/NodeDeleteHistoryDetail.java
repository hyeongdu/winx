package com.lge.winx.biz.biznodes.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "node_delete_history_detail")
@Getter
@Setter
@NoArgsConstructor
public class NodeDeleteHistoryDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_delete_history_id", nullable = false)
    private Long nodeDeleteHistoryId;

    @Column(name = "node_delete_table_code", length = 100, nullable = false)
    private String nodeDeleteTableCode;

    @Column(name = "node_ref_id", nullable = false)
    private Long nodeRefId;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;
}
