package com.lge.winx.biz.measure.submission.persistence.dto;

import com.querydsl.core.annotations.QueryProjection;
import lombok.Getter;

@Getter
public class MySubmissionMeasureDto {
    private final Long measureId;
    private final String trackingId;
    private final String measureName;
    private final String measureStatusCode;
    private final String measureLevelCode;
    private final Boolean secure;
    private final Boolean isSubmitted;
    private final Long submissionId;
    private final String comment;

    @QueryProjection
    public MySubmissionMeasureDto(Long measureId, String trackingId, String measureName,
            String measureStatusCode, String measureLevelCode, Boolean secure, Boolean isSubmitted,
            Long submissionId, String comment) {
        this.measureId = measureId;
        this.trackingId = trackingId;
        this.measureName = measureName;
        this.measureStatusCode = measureStatusCode;
        this.measureLevelCode = measureLevelCode;
        this.secure = secure;
        this.isSubmitted = isSubmitted;
        this.submissionId = submissionId;
        this.comment = comment;
    }
}
