package com.lge.winx.biz.foldertree.persistence.entity;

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

    @Column(name = "node_delete_history_id")
    private Long nodeDeleteHistoryId;

    @Column(name = "node_table_name_code", length = 100)
    private String nodeTableNameCode;

    @Column(name = "node_table_id")
    private Long nodeTableId;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;
}
