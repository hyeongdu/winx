package com.lge.winx.biz.lookup.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "measure_period")
@Getter
@Setter
@NoArgsConstructor
public class MeasurePeriod {

    @Id
    @Column(name = "cd", length = 50, nullable = false)
    private String cd;

    @Column(name = "year", length = 4, nullable = false)
    private String year;

    @Column(name = "is_start_year", nullable = false)
    private Boolean isStartYear;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", insertable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;
}
