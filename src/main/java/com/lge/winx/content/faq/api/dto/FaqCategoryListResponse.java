package com.lge.winx.content.faq.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "FAQ 카테고리 목록 조회 응답")
public class FaqCategoryListResponse {

    @Schema(description = "카테고리 목록")
    private List<FaqCategoryOptionResponse> categories = new ArrayList<>();

    public static FaqCategoryListResponse of(List<FaqCategoryOptionResponse> categories) {
        FaqCategoryListResponse response = new FaqCategoryListResponse();
        response.setCategories(categories == null ? new ArrayList<>() : categories);
        return response;
    }
}
