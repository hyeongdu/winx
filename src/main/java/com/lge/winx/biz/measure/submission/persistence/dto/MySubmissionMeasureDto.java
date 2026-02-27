package com.lge.winx.biz.measure.submission.persistence.dto;

import com.querydsl.core.annotations.QueryProjection;
import lombok.Getter;

@Getter
public class MySubmissionMeasureDto {
    private final Long measureId;
    private final String trackingId;
    private final String measureName;
    private final String measureStatusCode;
    private final Boolean isSubmitted;

    @QueryProjection
    public MySubmissionMeasureDto(Long measureId, String trackingId, String measureName, String measureStatusCode,
            Boolean isSubmitted) {
        this.measureId = measureId;
        this.trackingId = trackingId;
        this.measureName = measureName;
        this.measureStatusCode = measureStatusCode;
        this.isSubmitted = isSubmitted;
    }
}
