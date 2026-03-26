package com.lge.winx.biz.measure.shared.persistence.entity;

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

    /** 참고 테이블의 history ID (상세는 measure_log_target_code로 매핑된 테이블에서 조회) */
    @Column(name = "ref_history_id", nullable = false)
    private Long refHistoryId;

    /** 버전 관리 대상인 경우 참조 (nullable) */
    @Column(name = "version")
    private Integer version;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;
}
