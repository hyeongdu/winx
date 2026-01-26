package com.lge.winx.old.domain.measure;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.lge.winx.old.domain.common.CommonPotentialCategory;
import com.lge.winx.old.domain.user.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "potentials",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_measure_category_year",
        columnNames = {"measure_id", "potential_account_id", "year"}
    )
)
@Getter
@Setter
public class Potential {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "measure_id", nullable = false)
    private Measure measure;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "potential_account_id", nullable = false)
    private CommonPotentialCategory potentialAccount;
    
    @Column(name = "potential_account_name", length = 200)
    private String potentialAccountName;
    
    @Column(name = "year", nullable = false)
    private Integer year;
    
    // 월별 목표 금액 (1~12월)
    @Column(name = "target_amount_jan", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountJan = BigDecimal.ZERO;
    
    @Column(name = "target_amount_feb", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountFeb = BigDecimal.ZERO;
    
    @Column(name = "target_amount_mar", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountMar = BigDecimal.ZERO;
    
    @Column(name = "target_amount_apr", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountApr = BigDecimal.ZERO;
    
    @Column(name = "target_amount_may", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountMay = BigDecimal.ZERO;
    
    @Column(name = "target_amount_jun", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountJun = BigDecimal.ZERO;
    
    @Column(name = "target_amount_jul", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountJul = BigDecimal.ZERO;
    
    @Column(name = "target_amount_aug", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountAug = BigDecimal.ZERO;
    
    @Column(name = "target_amount_sep", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountSep = BigDecimal.ZERO;
    
    @Column(name = "target_amount_oct", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountOct = BigDecimal.ZERO;
    
    @Column(name = "target_amount_nov", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountNov = BigDecimal.ZERO;
    
    @Column(name = "target_amount_dec", nullable = false, precision = 15, scale = 2)
    private BigDecimal targetAmountDec = BigDecimal.ZERO;
    
    // 월별 실적 금액 (1~12월)
    @Column(name = "actual_amount_jan", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountJan = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_feb", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountFeb = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_mar", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountMar = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_apr", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountApr = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_may", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountMay = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_jun", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountJun = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_jul", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountJul = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_aug", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountAug = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_sep", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountSep = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_oct", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountOct = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_nov", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountNov = BigDecimal.ZERO;
    
    @Column(name = "actual_amount_dec", nullable = false, precision = 15, scale = 2)
    private BigDecimal actualAmountDec = BigDecimal.ZERO;
    
    // 편의 메서드: 월별 목표 금액 가져오기
    public BigDecimal getTargetAmountByMonth(int month) {
        switch (month) {
            case 1: return targetAmountJan;
            case 2: return targetAmountFeb;
            case 3: return targetAmountMar;
            case 4: return targetAmountApr;
            case 5: return targetAmountMay;
            case 6: return targetAmountJun;
            case 7: return targetAmountJul;
            case 8: return targetAmountAug;
            case 9: return targetAmountSep;
            case 10: return targetAmountOct;
            case 11: return targetAmountNov;
            case 12: return targetAmountDec;
            default: 
                throw new IllegalArgumentException("Invalid month: " + month + ". Month must be between 1 and 12.");
        }
    }
    
    // 편의 메서드: 월별 목표 금액 설정하기
    public void setTargetAmountByMonth(int month, BigDecimal amount) {
        if (amount == null) amount = BigDecimal.ZERO;
        switch (month) {
            case 1: targetAmountJan = amount; break;
            case 2: targetAmountFeb = amount; break;
            case 3: targetAmountMar = amount; break;
            case 4: targetAmountApr = amount; break;
            case 5: targetAmountMay = amount; break;
            case 6: targetAmountJun = amount; break;
            case 7: targetAmountJul = amount; break;
            case 8: targetAmountAug = amount; break;
            case 9: targetAmountSep = amount; break;
            case 10: targetAmountOct = amount; break;
            case 11: targetAmountNov = amount; break;
            case 12: targetAmountDec = amount; break;
            default: 
                throw new IllegalArgumentException("Invalid month: " + month + ". Month must be between 1 and 12.");
        }
    }
    
    // 편의 메서드: 월별 실적 금액 가져오기
    public BigDecimal getActualAmountByMonth(int month) {
        switch (month) {
            case 1: return actualAmountJan;
            case 2: return actualAmountFeb;
            case 3: return actualAmountMar;
            case 4: return actualAmountApr;
            case 5: return actualAmountMay;
            case 6: return actualAmountJun;
            case 7: return actualAmountJul;
            case 8: return actualAmountAug;
            case 9: return actualAmountSep;
            case 10: return actualAmountOct;
            case 11: return actualAmountNov;
            case 12: return actualAmountDec;
            default: 
                throw new IllegalArgumentException("Invalid month: " + month + ". Month must be between 1 and 12.");
        }
    }
    
    // 편의 메서드: 월별 실적 금액 설정하기
    public void setActualAmountByMonth(int month, BigDecimal amount) {
        if (amount == null) amount = BigDecimal.ZERO;
        switch (month) {
            case 1: actualAmountJan = amount; break;
            case 2: actualAmountFeb = amount; break;
            case 3: actualAmountMar = amount; break;
            case 4: actualAmountApr = amount; break;
            case 5: actualAmountMay = amount; break;
            case 6: actualAmountJun = amount; break;
            case 7: actualAmountJul = amount; break;
            case 8: actualAmountAug = amount; break;
            case 9: actualAmountSep = amount; break;
            case 10: actualAmountOct = amount; break;
            case 11: actualAmountNov = amount; break;
            case 12: actualAmountDec = amount; break;
            default: 
                throw new IllegalArgumentException("Invalid month: " + month + ". Month must be between 1 and 12.");
        }
    }
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "input_user_id")
    private User inputUser;
    
    @Column(name = "use_yn", nullable = false)
    private Boolean useYn = true;
    
    @Column(name = "registered_date", nullable = false, updatable = false)
    private LocalDateTime registeredDate;
    
    @Column(name = "modified_date")
    private LocalDateTime modifiedDate;
    
    @PrePersist
    protected void onCreate() {
        registeredDate = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        modifiedDate = LocalDateTime.now();
    }
}

