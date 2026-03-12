package com.lge.winx.fx.persistence.entity;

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
import lombok.ToString;
import org.hibernate.annotations.DynamicInsert;

/**
 * 환율 관리 엔티티.
 */
@Entity
@Table(name = "exchange_rate")
@Getter
@Setter
@NoArgsConstructor
@DynamicInsert
@ToString
public class ExchangeRate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    /** 연도 */
    @Column(name = "year", nullable = false)
    private Integer year;

    /** 비즈니스 ID (node_business.id 참조, NULL이면 전체 공용) */
    @Column(name = "node_business_id")
    private Long nodeBusinessId;

    /** 법인/본사 구분 */
    @Column(name = "subsidiary", length = 50)
    private String subsidiary = "HQ";

    /** 기준 통화 (From) */
    @Column(name = "from_currency_code", length = 10, nullable = false)
    private String fromCurrencyCode;

    /** 대상 통화 (To) */
    @Column(name = "to_currency_code", length = 10)
    private String toCurrencyCode = "KRW";

    /** 환율 타입 코드 (com_code.group_code='exchange_type_code' 참조) */
    @Column(name = "exchange_type_code", length = 20)
    private String exchangeTypeCode = "01";

    @Column(name = "jan", precision = 18, scale = 4)
    private BigDecimal jan;

    @Column(name = "feb", precision = 18, scale = 4)
    private BigDecimal feb;

    @Column(name = "mar", precision = 18, scale = 4)
    private BigDecimal mar;

    @Column(name = "apr", precision = 18, scale = 4)
    private BigDecimal apr;

    @Column(name = "may", precision = 18, scale = 4)
    private BigDecimal may;

    @Column(name = "jun", precision = 18, scale = 4)
    private BigDecimal jun;

    @Column(name = "jul", precision = 18, scale = 4)
    private BigDecimal jul;

    @Column(name = "aug", precision = 18, scale = 4)
    private BigDecimal aug;

    @Column(name = "sep", precision = 18, scale = 4)
    private BigDecimal sep;

    @Column(name = "oct", precision = 18, scale = 4)
    private BigDecimal oct;

    @Column(name = "nov", precision = 18, scale = 4)
    private BigDecimal nov;

    @Column(name = "dec", precision = 18, scale = 4)
    private BigDecimal dec;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId = "SYSTEM";

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
