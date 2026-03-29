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
@Table(name = "measure_potential_history")
@Getter
@Setter
@NoArgsConstructor
public class MeasurePotentialHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "measure_potential_id")
    private Long measurePotentialId;

    @Column(name = "node_measure_id")
    private Long nodeMeasureId;

    @Column(name = "measure_account_code", length = 50)
    private String measureAccountCode;

    @Column(name = "measure_account_name", length = 200)
    private String measureAccountName;

    @Column(name = "currency_code", length = 10)
    private String currencyCode;

    @Column(name = "version")
    private Integer version;

    @Column(name = "is_changed")
    private Boolean isChanged;

    @Column(name = "is_changed_measure_account_code")
    private Boolean isChangedMeasureAccountCode;

    @Column(name = "is_changed_measure_account_name")
    private Boolean isChangedMeasureAccountName;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;
}
