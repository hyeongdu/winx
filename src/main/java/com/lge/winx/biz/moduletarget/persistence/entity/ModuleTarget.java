package com.lge.winx.biz.moduletarget.persistence.entity;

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
@Entity
@Table(name = "module_target")
@Getter
@NoArgsConstructor
public class ModuleTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "node_module_id", nullable = false)
    private Long nodeModuleId;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "year", nullable = false)
    private Integer year;

    @Column(name = "currency_code", length = 10, nullable = false)
    private String currencyCode;

    @Column(name = "amount_jan", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountJan;

    @Column(name = "amount_feb", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountFeb;

    @Column(name = "amount_mar", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountMar;

    @Column(name = "amount_apr", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountApr;

    @Column(name = "amount_may", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountMay;

    @Column(name = "amount_jun", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountJun;

    @Column(name = "amount_jul", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountJul;

    @Column(name = "amount_aug", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountAug;

    @Column(name = "amount_sep", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountSep;

    @Column(name = "amount_oct", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountOct;

    @Column(name = "amount_nov", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountNov;

    @Column(name = "amount_dec", precision = 15, scale = 2, nullable = false)
    private BigDecimal amountDec;

    @Column(name = "total_amount", precision = 15, scale = 2, nullable = false)
    private BigDecimal totalAmount;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

    private ModuleTarget(
            Long nodeModuleId,
            Long nodeBusinessId,
            Integer year,
            String currencyCode,
            BigDecimal totalAmount,
            BigDecimal amountJan,
            BigDecimal amountFeb,
            BigDecimal amountMar,
            BigDecimal amountApr,
            BigDecimal amountMay,
            BigDecimal amountJun,
            BigDecimal amountJul,
            BigDecimal amountAug,
            BigDecimal amountSep,
            BigDecimal amountOct,
            BigDecimal amountNov,
            BigDecimal amountDec,
            String regId,
            LocalDateTime regDtm) {
        this.nodeModuleId = nodeModuleId;
        this.nodeBusinessId = nodeBusinessId;
        this.year = year;
        this.currencyCode = currencyCode;
        this.totalAmount = totalAmount;
        this.amountJan = amountJan;
        this.amountFeb = amountFeb;
        this.amountMar = amountMar;
        this.amountApr = amountApr;
        this.amountMay = amountMay;
        this.amountJun = amountJun;
        this.amountJul = amountJul;
        this.amountAug = amountAug;
        this.amountSep = amountSep;
        this.amountOct = amountOct;
        this.amountNov = amountNov;
        this.amountDec = amountDec;
        this.isActive = true;
        this.regId = regId;
        this.regDtm = regDtm;
    }

    public static ModuleTarget create(
            Long nodeModuleId,
            Long nodeBusinessId,
            Integer year,
            String currencyCode,
            BigDecimal totalAmount,
            BigDecimal amountJan,
            BigDecimal amountFeb,
            BigDecimal amountMar,
            BigDecimal amountApr,
            BigDecimal amountMay,
            BigDecimal amountJun,
            BigDecimal amountJul,
            BigDecimal amountAug,
            BigDecimal amountSep,
            BigDecimal amountOct,
            BigDecimal amountNov,
            BigDecimal amountDec,
            String regId,
            LocalDateTime regDtm) {
        return new ModuleTarget(
                nodeModuleId,
                nodeBusinessId,
                year,
                currencyCode,
                totalAmount,
                amountJan,
                amountFeb,
                amountMar,
                amountApr,
                amountMay,
                amountJun,
                amountJul,
                amountAug,
                amountSep,
                amountOct,
                amountNov,
                amountDec,
                regId,
                regDtm);
    }

    public void updateForTargetUpload(
            String currencyCode,
            BigDecimal totalAmount,
            BigDecimal amountJan,
            BigDecimal amountFeb,
            BigDecimal amountMar,
            BigDecimal amountApr,
            BigDecimal amountMay,
            BigDecimal amountJun,
            BigDecimal amountJul,
            BigDecimal amountAug,
            BigDecimal amountSep,
            BigDecimal amountOct,
            BigDecimal amountNov,
            BigDecimal amountDec,
            String updId,
            LocalDateTime updDtm) {
        this.currencyCode = currencyCode;
        this.totalAmount = totalAmount;
        this.amountJan = amountJan;
        this.amountFeb = amountFeb;
        this.amountMar = amountMar;
        this.amountApr = amountApr;
        this.amountMay = amountMay;
        this.amountJun = amountJun;
        this.amountJul = amountJul;
        this.amountAug = amountAug;
        this.amountSep = amountSep;
        this.amountOct = amountOct;
        this.amountNov = amountNov;
        this.amountDec = amountDec;
        this.updId = updId;
        this.updDtm = updDtm;
    }
}
