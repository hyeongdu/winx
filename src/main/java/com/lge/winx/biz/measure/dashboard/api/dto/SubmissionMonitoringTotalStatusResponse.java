package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(staticName = "of")
@Schema(description = "Submission Monitoring 전체 제출 현황 요약 응답")
public class SubmissionMonitoringTotalStatusResponse {

    @Schema(description = "전체 제출 대상 Measure 개수")
    private final Long requiredSubmissionCount;

    @Schema(description = "이번 달 제출 완료 개수")
    private final Long submittedCount;

    @Schema(description = "제출률(%)")
    private final BigDecimal submissionRate;

    public int getSubmissionRateValue() {
        return submissionRate == null ? 0 : submissionRate.intValue();
    }
}
