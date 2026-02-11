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
@Schema(description = "Measure Type 등록 요청. 코드는 MT0001 형식으로 자동 생성. sortOrder 필수.")
public class CreateMeasureTypeRequest {

    @NotBlank
    @Schema(description = "한글명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @NotBlank
    @Schema(description = "영문명", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nameEn;

    @NotNull
    @Schema(description = "정렬 순서 (필수). 해당 값 이상인 기존 건은 뒤로 밀림", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer sortOrder;

    @NotNull
    @Schema(description = "활성 여부", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean isActive;
}
