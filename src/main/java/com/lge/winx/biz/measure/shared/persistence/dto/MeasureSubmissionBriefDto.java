package com.lge.winx.biz.measure.shared.persistence.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class MeasureSubmissionBriefDto {
    private LocalDateTime submittedDate;
}
