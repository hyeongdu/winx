package com.lge.winx.biz.measure.shared.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 메저 보안 열람 권한 사용자 (measure_security_user)
 */
@Entity
@Table(
        name = "measure_security_user",
        uniqueConstraints =
                @UniqueConstraint(name = "uk_measure_reader", columnNames = {"node_measure_id", "reader_id"}),
        indexes = @Index(name = "idx_reader_id", columnList = "reader_id"))
@Getter
@Setter
@NoArgsConstructor
public class MeasureSecurityUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_measure_id", nullable = false)
    private Long nodeMeasureId;

    @Column(name = "reader_id", nullable = false)
    private Long readerId;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
