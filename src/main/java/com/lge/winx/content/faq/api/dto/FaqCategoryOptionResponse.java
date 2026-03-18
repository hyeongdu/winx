package com.lge.winx.content.faq.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "FAQ 카테고리 선택 항목")
public class FaqCategoryOptionResponse {

    @Schema(description = "카테고리 코드", example = "C0001")
    private String categoryCode;

    @Schema(description = "카테고리명", example = "권한 및 계정")
    private String categoryName;

    public static FaqCategoryOptionResponse of(String categoryCode, String categoryName) {
        FaqCategoryOptionResponse response = new FaqCategoryOptionResponse();
        response.setCategoryCode(categoryCode);
        response.setCategoryName(categoryName);
        return response;
    }
}
