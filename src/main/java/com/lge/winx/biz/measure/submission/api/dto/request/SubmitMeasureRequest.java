package com.lge.winx.biz.measure.submission.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;

@Getter
@Schema(description = "Measure Submission 제출 요청")
public class SubmitMeasureRequest {

    @Schema(description = "기존 제출 ID (재제출 시 전달, 신규 제출 시 null)", example = "42")
    private Long submissionId;

    @Schema(description = "Act/FC 데이터 조회 일시 (stale 검증용)", example = "2026-02-27T15:00:00")
    private LocalDateTime fetchedAt;

    @Schema(description = "제출 코멘트", example = "이번 달 실적 반영 완료")
    private String comment;
}
