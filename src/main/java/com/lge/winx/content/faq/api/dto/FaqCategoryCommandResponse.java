package com.lge.winx.content.faq.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "FAQ 카테고리 등록/수정 응답")
public class FaqCategoryCommandResponse {

    @Schema(description = "카테고리 코드", example = "C0001")
    private String categoryCode;

    @Schema(description = "카테고리명", example = "권한 및 계정")
    private String categoryName;

    @Schema(description = "등록일시")
    private LocalDateTime regDtm;

    @Schema(description = "수정일시", nullable = true)
    private LocalDateTime updDtm;

    public static FaqCategoryCommandResponse of(
            String categoryCode,
            String categoryName,
            LocalDateTime regDtm,
            LocalDateTime updDtm) {
        FaqCategoryCommandResponse response = new FaqCategoryCommandResponse();
        response.setCategoryCode(categoryCode);
        response.setCategoryName(categoryName);
        response.setRegDtm(regDtm);
        response.setUpdDtm(updDtm);
        return response;
    }
}
