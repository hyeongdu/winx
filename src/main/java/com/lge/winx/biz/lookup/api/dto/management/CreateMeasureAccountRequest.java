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
@Schema(description = "Measure Account 등록 요청. 코드는 AC0001 형식으로 자동 생성. 자식인 경우 parentCode 필수.")
public class CreateMeasureAccountRequest {

    @NotNull
    @Schema(description = "depth(레벨). 1: 최상위, 2: 하위", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer level;

    @Schema(description = "부모 코드. 자식 계정 등록 시 필수")
    private String parentCode;

    @NotBlank
    @Schema(description = "한글명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotBlank
    @Schema(description = "영문명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nameEn;

    @NotNull
    @Min(1)
    @Schema(description = "정렬 순서 (필수, 1 이상). 0 미만·0 불가. 기타 KPI(AC0000)보다 작아야 함", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sortOrder;

    @Schema(description = "합계 여부", example = "false")
    private Boolean isTotal;

    @Schema(description = "표시 여부", example = "true")
    private Boolean isDisplay;

    @NotNull
    @Schema(description = "활성 여부", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean isActive;
}
