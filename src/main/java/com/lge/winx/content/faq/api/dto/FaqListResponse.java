package com.lge.winx.content.faq.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "FAQ 전체 목록 조회 응답")
public class FaqListResponse {

    @Schema(description = "카테고리별 FAQ 목록")
    private List<FaqCategoryGroupResponse> categories = new ArrayList<>();

    public static FaqListResponse of(List<FaqCategoryGroupResponse> categories) {
        FaqListResponse response = new FaqListResponse();
        response.setCategories(categories == null ? new ArrayList<>() : categories);
        return response;
    }
}
