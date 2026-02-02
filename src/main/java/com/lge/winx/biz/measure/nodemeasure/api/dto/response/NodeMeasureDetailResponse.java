package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure 상세 응답 (등록/구체화/실행/수익화)")
public class NodeMeasureDetailResponse {

    /** 패키지 내부 전용 DTO (섹션 타입은 외부에서 직접 사용하지 않음). */
    @Schema(description = "등록 섹션")
    private RegistrationSectionResponse registration;

    /** 패키지 내부 전용 DTO (섹션 타입은 외부에서 직접 사용하지 않음). */
    @Schema(description = "구체화 섹션")
    private SpecificationSectionResponse specification;

    /** 패키지 내부 전용 DTO (섹션 타입은 외부에서 직접 사용하지 않음). */
    @Schema(description = "실행 섹션")
    private ExecutionSectionResponse execution;

    /** 패키지 내부 전용 DTO (섹션 타입은 외부에서 직접 사용하지 않음). */
    @Schema(description = "수익화 섹션")
    private RealizationSectionResponse realization;
}
