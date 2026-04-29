package com.lge.winx.biz.biznodes.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
@Schema(description = "모듈에 연결된 Measure Type 한 건")
public class ModuleMeasureTypeItemResponse {

    @Schema(description = "Measure Type 코드", example = "MT0001")
    private final String code;

    @Schema(description = "표시명 (lang에 따라 국문 name 또는 영문 name_en, 없으면 국문 폴백)")
    private final String name;

    @Schema(description = "활성 여부 (사업 룩업 우선, 없으면 마스터 기준)")
    private final Boolean isActive;
}
