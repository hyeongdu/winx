package com.lge.winx.biz.measure.shared.persistence.dto;

import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MeasureTaskBriefDto {
    private String action;
    private LocalDate startDate;
    private LocalDate endDate;
}
