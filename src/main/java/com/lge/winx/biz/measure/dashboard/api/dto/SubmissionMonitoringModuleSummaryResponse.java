package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor(staticName = "of")
@Schema(description = "Submission Monitoring 모듈별 제출 현황 요약 응답")
public class SubmissionMonitoringModuleSummaryResponse {

    @Schema(description = "응답 시각")
    private final OffsetDateTime asOf;

    @Schema(description = "조회 스코프")
    private final Scope scope;

    @Schema(description = "전체 요약")
    private final Total total;

    @Schema(description = "모듈별 요약")
    private final List<ModuleItem> modules;

    @Getter
    @AllArgsConstructor(staticName = "of")
    @Schema(description = "조회 스코프 정보")
    public static class Scope {
        @Schema(description = "사업 ID")
        private final Long businessId;
        @Schema(description = "기준 연도")
        private final Integer year;
        @Schema(description = "기준 월")
        private final Integer month;
    }

    @Getter
    @AllArgsConstructor(staticName = "of")
    @Schema(description = "전체 집계")
    public static class Total {
        @Schema(description = "모듈 개수")
        private final Integer moduleCount;
        @Schema(description = "전체 제출 대상 Measure 개수")
        private final Long requiredSubmissionCount;
        @Schema(description = "이번 달 제출 완료 개수")
        private final Long submittedCount;
        @Schema(description = "제출률(%)")
        private final BigDecimal submissionRate;
    }

    @Getter
    @AllArgsConstructor(staticName = "of")
    @Schema(description = "모듈별 집계")
    public static class ModuleItem {
        @Schema(description = "모듈 ID")
        private final Long moduleId;
        @Schema(description = "모듈명")
        private final String moduleName;
        @Schema(description = "해당 모듈 제출 대상 Measure 개수")
        private final Long requiredSubmissionCount;
        @Schema(description = "해당 모듈 이번 달 제출 완료 개수")
        private final Long submittedCount;
        @Schema(description = "제출률(%)")
        private final BigDecimal submissionRate;
    }
}
