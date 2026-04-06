package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@Schema(description = "모듈에 연결된 Measure Type 목록 (코드·표시명)")
public class ModuleMeasureTypesResponse {

    @Schema(description = "모듈 ID", example = "1")
    private final Long moduleId;

    @Schema(description = "Measure Type 항목 (measure_type.sort_order 기준 정렬)")
    private final List<ModuleMeasureTypeItemResponse> measureTypes;
}
