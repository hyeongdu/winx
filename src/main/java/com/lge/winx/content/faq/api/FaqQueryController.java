package com.lge.winx.content.faq.api;

import com.lge.winx.content.faq.api.dto.FaqListResponse;
import com.lge.winx.content.faq.application.port.FaqQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2")
@RequiredArgsConstructor
@Validated
@Tag(name = "V2 FAQ", description = "V2 FAQ 조회 API")
public class FaqQueryController {

    private final FaqQueryUseCase faqQueryUseCase;

    @GetMapping("/faqs")
    @Operation(
            summary = "FAQ 전체 목록 조회",
            description = "전체 사용자가 조회 가능한 시스템 공통 FAQ 목록입니다. "
                    + "응답은 카테고리 그룹 구조로 반환하며, 카테고리는 등록일시/코드 오름차순, FAQ는 등록일시/ID 오름차순으로 정렬됩니다.")
    public BaseResDto<FaqListResponse> getFaqs() {
        return BaseResDto.success(faqQueryUseCase.getFaqList());
    }
}
