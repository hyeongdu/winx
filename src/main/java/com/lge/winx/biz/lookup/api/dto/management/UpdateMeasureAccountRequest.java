package com.lge.winx.biz.lookup.api.dto.management;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Measure Account 수정 요청. name, nameEn, sortOrder, isActive만 수정 가능. AC0001(Not Applicable) 및 그 자식, AC0000/AC0146(기타 KPI)은 코드·sortOrder 수정 불가. sortOrder는 1 이상만 허용.")
public class UpdateMeasureAccountRequest {

    @NotBlank
    @Schema(description = "한글명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotBlank
    @Schema(description = "영문명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nameEn;

    @NotNull
    @Min(1)
    @Schema(description = "정렬 순서 (1 이상, 0 불가). AC0000/AC0146/AC0001 및 AC0001 자식인 경우 무시됨", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sortOrder;

    @NotNull
    @Schema(description = "활성 여부", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean isActive;
}
