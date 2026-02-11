package com.lge.winx.biz.lookup.api.dto.management;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure Frequency 수정 요청. name, nameEn, sortOrder, isActive만 수정 가능.")
public class UpdateMeasureFrequencyRequest {

    @NotBlank
    @Schema(description = "한글명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotBlank
    @Schema(description = "영문명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nameEn;

    @NotNull
    @Schema(description = "정렬 순서", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sortOrder;

    @NotNull
    @Schema(description = "활성 여부", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean isActive;
}
