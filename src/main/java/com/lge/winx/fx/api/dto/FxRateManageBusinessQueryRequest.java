package com.lge.winx.fx.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "FX Rate 관리 조회 요청 (해당 사업)")
public class FxRateManageBusinessQueryRequest {

    @NotNull(message = "year는 필수값입니다.")
    @Schema(description = "연도", example = "2029", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer year;

    @NotNull(message = "nodeBusinessId는 필수값입니다.")
    @Schema(description = "비즈니스 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeBusinessId;
}
