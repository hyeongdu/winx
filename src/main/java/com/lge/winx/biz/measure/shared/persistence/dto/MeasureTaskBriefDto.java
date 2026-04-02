package com.lge.winx.biz.measure.shared.persistence.dto;

import com.lge.winx.shared.AppClock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import lombok.Getter;

@Getter
public class MeasureTaskBriefDto {
    private final String action;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final int days;

    public MeasureTaskBriefDto(String action, LocalDate startDate, LocalDate endDate) {
        this.action = action;
        this.startDate = startDate;
        this.endDate = endDate;
        this.days = endDate != null
                ? (int) ChronoUnit.DAYS.between(endDate, AppClock.today())
                : 0;
    }
}
