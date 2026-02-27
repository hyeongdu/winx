package com.lge.winx.biz.measure.submission.api.dto.response;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import java.util.List;

@Getter
@Builder
@Schema(description = "하단 실행 현황 통합 응답 DTO")
public class ImplementationStatusResponse {

    @Schema(description = "실행 Task 현황 리스트")
    private List<TaskExecutionItemResponse> tasks;

    @Schema(description = "수익화 현황(Potential) 리스트")
    private List<PotentialStatusItemResponse> potentials;
}
