package com.lge.winx.biz.lookup.api.dto.management;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Lookup 사업별 활성 여부 수정 요청 (Measure Type/Frequency/Customized/Account 공통)")
public class UpdateLookupBusinessRequest {

    @NotNull
    @Schema(description = "사업 ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeBusinessId;

    @NotNull
    @Schema(description = "활성 여부", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean isActive;
}
