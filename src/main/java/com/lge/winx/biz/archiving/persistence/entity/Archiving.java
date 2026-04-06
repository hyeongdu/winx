package com.lge.winx.biz.archiving.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "archiving")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Archiving {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", length = 255, nullable = false)
    private String name;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "capture_forecast_year", length = 4)
    private String captureForecastYear;

    @Column(name = "capture_forecast_month", length = 2)
    private String captureForecastMonth;

    @Column(name = "is_captured", nullable = false, columnDefinition = "tinyint(1) default 0")
    private Boolean isCaptured;

    @Column(name = "reg_id", length = 255, nullable = false, updatable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false, updatable = false)
    private LocalDateTime regDtm;

    @Builder
    public Archiving(String name, Long nodeBusinessId, String captureForecastYear, String captureForecastMonth, Boolean isCaptured, String regId, LocalDateTime regDtm) {
        this.name = name;
        this.nodeBusinessId = nodeBusinessId;
        this.captureForecastYear = captureForecastYear;
        this.captureForecastMonth = captureForecastMonth;
        this.isCaptured = isCaptured != null ? isCaptured : false;
        this.regId = regId;
        this.regDtm = regDtm;
    }
}
