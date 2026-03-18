package com.lge.winx.content.faq.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "FAQ 카테고리 그룹")
public class FaqCategoryGroupResponse {

    @Schema(description = "카테고리 코드", example = "C0001")
    private String categoryCode;

    @Schema(description = "카테고리명", example = "권한 및 계정")
    private String categoryName;

    @Schema(description = "카테고리 소속 FAQ 목록")
    private List<FaqItemResponse> faqs = new ArrayList<>();

    public static FaqCategoryGroupResponse of(
            String categoryCode,
            String categoryName,
            List<FaqItemResponse> faqs) {
        FaqCategoryGroupResponse response = new FaqCategoryGroupResponse();
        response.setCategoryCode(categoryCode);
        response.setCategoryName(categoryName);
        response.setFaqs(faqs == null ? new ArrayList<>() : faqs);
        return response;
    }
}
