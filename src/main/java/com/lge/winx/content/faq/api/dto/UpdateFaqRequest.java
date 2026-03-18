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
@Schema(description = "FAQ 수정 요청")
public class UpdateFaqRequest {

    @NotBlank
    @Size(max = 50)
    @Schema(description = "FAQ 카테고리 코드", example = "C0002", requiredMode = Schema.RequiredMode.REQUIRED)
    private String faqCategoryCode;

    @NotBlank
    @Size(max = 500)
    @Schema(
            description = "질문. trim 후 저장되며 중복은 허용됩니다.",
            example = "리포트를 다운로드하려면?",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String question;

    @NotBlank
    @Size(max = 5000)
    @Schema(
            description = "답변. trim 후 저장되며 서비스 단에서 최대 5000자까지 허용합니다.",
            example = "대시보드 우측 상단의 다운로드 버튼을 이용하세요.",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String answer;
}
