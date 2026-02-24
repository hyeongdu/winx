package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Potential 영역 응답 (Plan 및 Act/FC)")
public class PotentialExecutionSectionResponse {

    @Schema(description = "Potential Plan (계획) 목록")
    private List<PotentialExecutionItemResponse> planList;

    @Schema(description = "Potential Act/FC (실제/예상) 목록")
    private List<PotentialExecutionItemResponse> executionList;
}
