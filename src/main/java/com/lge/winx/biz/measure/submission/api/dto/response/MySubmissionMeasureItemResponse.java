package com.lge.winx.biz.measure.submission.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "나의 Measure List (제출 현황) 아이템 응답 DTO")
public class MySubmissionMeasureItemResponse {

    @Schema(description = "Node Measure ID", example = "10")
    private Long measureId;

    @Schema(description = "Measure 식별 코드", example = "M-0001")
    private String trackingId;

    @Schema(description = "Measure 이름", example = "Cost Reduction Initiative")
    private String measureName;

    @Schema(description = "보안 Measure 여부 (node_measure.is_secure), JSON 키는 isSecure")
    @JsonProperty("isSecure")
    private boolean isSecure;

    @Schema(description = "진행 상태명 (ComMeasureStatusCode 활용)", example = "Started")
    private String measureStatus;

    @Schema(description = "제출 상태 (true: 제출완료, false: 대기중)", example = "true")
    private Boolean isSubmitted;

    @Schema(description = "MeasureSubmission ID (제출 이력이 있는 경우, 없으면 null)", example = "42")
    private Long submissionId;

    @Schema(description = "제출 코멘트 (제출 이력이 있는 경우 최신 값, 없으면 null)", example = "이번 달 실적 반영 완료")
    private String comment;

    @Schema(description = "마감일", example = "2026-02-27")
    private LocalDateTime deadline;

    @Schema(description = "제출 가능 여부", example = "true")
    private Boolean canSubmit;
}
