package com.lge.winx.biz.measure.shared.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "measure_potential_detail_history")
@Getter
@Setter
@NoArgsConstructor
public class MeasurePotentialDetailHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "measure_potential_detail_id")
    private Long measurePotentialDetailId;

    @Column(name = "measure_potential_history_id")
    private Long measurePotentialHistoryId;

    @Column(name = "year")
    private Integer year;

    @Column(name = "version")
    private Integer version;

    @Column(name = "amount_jan", precision = 15, scale = 2)
    private BigDecimal amountJan;

    @Column(name = "amount_feb", precision = 15, scale = 2)
    private BigDecimal amountFeb;

    @Column(name = "amount_mar", precision = 15, scale = 2)
    private BigDecimal amountMar;

    @Column(name = "amount_apr", precision = 15, scale = 2)
    private BigDecimal amountApr;

    @Column(name = "amount_may", precision = 15, scale = 2)
    private BigDecimal amountMay;

    @Column(name = "amount_jun", precision = 15, scale = 2)
    private BigDecimal amountJun;

    @Column(name = "amount_jul", precision = 15, scale = 2)
    private BigDecimal amountJul;

    @Column(name = "amount_aug", precision = 15, scale = 2)
    private BigDecimal amountAug;

    @Column(name = "amount_sep", precision = 15, scale = 2)
    private BigDecimal amountSep;

    @Column(name = "amount_oct", precision = 15, scale = 2)
    private BigDecimal amountOct;

    @Column(name = "amount_nov", precision = 15, scale = 2)
    private BigDecimal amountNov;

    @Column(name = "amount_dec", precision = 15, scale = 2)
    private BigDecimal amountDec;

    @Column(name = "total_amount", precision = 15, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "is_changed_jan")
    private Boolean isChangedJan;

    @Column(name = "is_changed_feb")
    private Boolean isChangedFeb;

    @Column(name = "is_changed_mar")
    private Boolean isChangedMar;

    @Column(name = "is_changed_apr")
    private Boolean isChangedApr;

    @Column(name = "is_changed_may")
    private Boolean isChangedMay;

    @Column(name = "is_changed_jun")
    private Boolean isChangedJun;

    @Column(name = "is_changed_jul")
    private Boolean isChangedJul;

    @Column(name = "is_changed_aug")
    private Boolean isChangedAug;

    @Column(name = "is_changed_sep")
    private Boolean isChangedSep;

    @Column(name = "is_changed_oct")
    private Boolean isChangedOct;

    @Column(name = "is_changed_nov")
    private Boolean isChangedNov;

    @Column(name = "is_changed_dec")
    private Boolean isChangedDec;

    @Column(name = "is_changed_total_amount")
    private Boolean isChangedTotalAmount;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;
}
