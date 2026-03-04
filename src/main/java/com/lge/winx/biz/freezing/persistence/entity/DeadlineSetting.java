package com.lge.winx.biz.freezing.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "deadline_setting")
@Getter
@Setter
public class DeadlineSetting {

    public enum SettingType {
        AUTO, MANUAL
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "year")
    private Integer year;

    @Column(name = "month")
    private Integer month;

    @Column(name = "day")
    private Integer day;

    @Column(name = "time", nullable = false)
    private java.time.LocalTime time;

    @Column(name = "is_monthly_repeat", nullable = false)
    private Boolean isMonthlyRepeat;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = false;

    @Column(name = "reg_id", length = 255, nullable = false, updatable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false, updatable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

}
