package com.lge.winx.biz.measure.shared.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 메저 업데이트 일시 추적 테이블 (node_measure_update_time)
 */
@Entity
@Table(
    name = "node_measure_update_time",
    uniqueConstraints = @UniqueConstraint(name = "uk_node_measure_id", columnNames = "node_measure_id")
)
@Getter
@Setter
@NoArgsConstructor
public class NodeMeasureUpdateTime {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_measure_id", nullable = false)
    private Long nodeMeasureId;

    @Column(name = "prev_upd_dtm")
    private LocalDateTime prevUpdDtm;

    @Column(name = "current_upd_dtm")
    private LocalDateTime currentUpdDtm;
}
