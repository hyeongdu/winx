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
import lombok.Setter;

@Entity
@Table(name = "module_target")
@Getter
@Setter
@NoArgsConstructor
public class ModuleTarget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_module_id")
    private Long nodeModuleId;

    @Column(name = "node_business_id")
    private Long nodeBusinessId;

    @Column(name = "year")
    private Integer year;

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

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "reg_id", length = 255)
    private String regId;

    @Column(name = "reg_dtm")
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
