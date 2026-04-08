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
@Table(name = "measure_annual_forecast")
@Getter
@Setter
@NoArgsConstructor
public class MeasureAnnualForecast {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "node_module_id", nullable = false)
    private Long nodeModuleId;

    @Column(name = "node_workstream_id", nullable = false)
    private Long nodeWorkstreamId;

    @Column(name = "node_project_id")
    private Long nodeProjectId;

    @Column(name = "node_initiative_id", nullable = false)
    private Long nodeInitiativeId;

    @Column(name = "node_measure_id", nullable = false)
    private Long nodeMeasureId;

    @Column(name = "capture_forecast_year", length = 4, nullable = false)
    private String captureForecastYear;

    @Column(name = "capture_forecast_month", length = 2, nullable = false)
    private String captureForecastMonth;

    @Column(name = "measure_status_code", length = 50, nullable = false)
    private String measureStatusCode;

    @Column(name = "measure_level_code", length = 10, nullable = false)
    private String measureLevelCode;

    @Column(name = "target_year", length = 4, nullable = false)
    private String targetYear;

    @Column(name = "currency_code", length = 10, nullable = false)
    private String currencyCode;

    @Column(name = "total_amount_jan", precision = 15, scale = 2)
    private BigDecimal totalAmountJan;

    @Column(name = "total_amount_feb", precision = 15, scale = 2)
    private BigDecimal totalAmountFeb;

    @Column(name = "total_amount_mar", precision = 15, scale = 2)
    private BigDecimal totalAmountMar;

    @Column(name = "total_amount_apr", precision = 15, scale = 2)
    private BigDecimal totalAmountApr;

    @Column(name = "total_amount_may", precision = 15, scale = 2)
    private BigDecimal totalAmountMay;

    @Column(name = "total_amount_jun", precision = 15, scale = 2)
    private BigDecimal totalAmountJun;

    @Column(name = "total_amount_jul", precision = 15, scale = 2)
    private BigDecimal totalAmountJul;

    @Column(name = "total_amount_aug", precision = 15, scale = 2)
    private BigDecimal totalAmountAug;

    @Column(name = "total_amount_sep", precision = 15, scale = 2)
    private BigDecimal totalAmountSep;

    @Column(name = "total_amount_oct", precision = 15, scale = 2)
    private BigDecimal totalAmountOct;

    @Column(name = "total_amount_nov", precision = 15, scale = 2)
    private BigDecimal totalAmountNov;

    @Column(name = "total_amount_dec", precision = 15, scale = 2)
    private BigDecimal totalAmountDec;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;
}
