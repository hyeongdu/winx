package com.lge.winx.biz.measure.submission.api.dto.response;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "하단 실행 현황 통합 응답 DTO")
public class ImplementationStatusResponse {

    @Schema(description = "Act/FC 데이터 조회 일시 (stale 검증용)", example = "2026-02-27T15:00:00")
    private LocalDateTime fetchedAt;

    @Schema(description = "이번 달 제출 코멘트 (제출 이력이 있는 경우, 없으면 null)", example = "이번 달 실적 반영 완료")
    private String comment;

    @Schema(description = "통화 코드", example = "KRW")
    private String currency;

    @Schema(description = "실행 Task 현황 리스트")
    private List<TaskExecutionItemResponse> tasks;

    @Schema(description = "수익화 현황(Potential) 리스트")
    private List<PotentialStatusItemResponse> potentials;
}
