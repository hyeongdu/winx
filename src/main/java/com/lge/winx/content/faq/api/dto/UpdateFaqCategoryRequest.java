package com.lge.winx.content.faq.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "FAQ 카테고리 수정 요청")
public class UpdateFaqCategoryRequest {

    @NotBlank
    @Size(max = 100)
    @Schema(
            description = "카테고리명. trim 후 저장되며 blank는 허용되지 않습니다.",
            example = "권한 / 계정",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;
}
