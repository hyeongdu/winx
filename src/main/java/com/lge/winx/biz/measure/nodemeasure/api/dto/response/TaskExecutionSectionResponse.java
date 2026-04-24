package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Task 섹션 응답")
public class TaskExecutionSectionResponse {

    @Schema(description = "신규 Task 등록 시 사용할 trackingId", example = "4")
    private Integer nextTrackingId;

    @Schema(description = "Task 목록")
    private List<TaskExecutionItemResponse> tasks;
}
