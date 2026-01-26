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
@Table(name = "measure_log")
@Getter
@Setter
@NoArgsConstructor
public class MeasureLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_measure_id")
    private Long nodeMeasureId;

    @Column(name = "measure_level_code", length = 10)
    private String measureLevelCode;

    @Column(name = "measure_log_target_code", length = 50)
    private String measureLogTargetCode;

    @Column(name = "measure_log_type_code", length = 50)
    private String measureLogTypeCode;

    @Column(name = "ref_history_id")
    private Long refHistoryId;

    @Column(name = "actor_id", length = 255)
    private String actorId;

    @Lob
    @Column(name = "comment")
    private String comment;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;
}
