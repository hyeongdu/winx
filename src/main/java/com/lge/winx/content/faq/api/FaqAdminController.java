package com.lge.winx.content.faq.api;

import com.lge.winx.content.faq.api.dto.CreateFaqCategoryRequest;
import com.lge.winx.content.faq.api.dto.CreateFaqRequest;
import com.lge.winx.content.faq.api.dto.FaqCategoryCommandResponse;
import com.lge.winx.content.faq.api.dto.FaqCategoryListResponse;
import com.lge.winx.content.faq.api.dto.FaqCommandResponse;
import com.lge.winx.content.faq.api.dto.UpdateFaqCategoryRequest;
import com.lge.winx.content.faq.api.dto.UpdateFaqRequest;
import com.lge.winx.content.faq.application.port.FaqAdminUseCase;
import com.lge.winx.content.faq.application.port.FaqQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v2/admin")
@RequiredArgsConstructor
@Validated
@Tag(name = "V2 FAQ Admin", description = "V2 FAQ 관리 API")
public class FaqAdminController {

    private final FaqQueryUseCase faqQueryUseCase;
    private final FaqAdminUseCase faqAdminUseCase;

    @GetMapping("/faq-categories")
    @Operation(
            summary = "FAQ 카테고리 목록 조회",
            description = "관리자 화면 드롭다운 구성을 위한 FAQ 카테고리 전체 목록을 조회합니다. "
                    + "정렬은 등록일시 오름차순, 코드 오름차순입니다.")
    public BaseResDto<FaqCategoryListResponse> getCategories() {
        return BaseResDto.success(faqQueryUseCase.getAdminCategoryList());
    }

    @PostMapping("/faq-categories")
    @Operation(
            summary = "FAQ 카테고리 등록",
            description = "FAQ 카테고리를 등록합니다. "
                    + "카테고리 코드는 서버에서 C0001 형식으로 자동 생성하며, 이름은 trim 후 저장합니다. "
                    + "이름 중복 시 예외가 발생합니다.")
    public BaseResDto<FaqCategoryCommandResponse> createCategory(@Valid @RequestBody CreateFaqCategoryRequest request) {
        return BaseResDto.success(faqAdminUseCase.createCategory(request));
    }

    @PutMapping("/faq-categories/{categoryCode}")
    @Operation(
            summary = "FAQ 카테고리 수정",
            description = "지정한 FAQ 카테고리명을 수정합니다. "
                    + "존재하지 않는 categoryCode이거나 중복 이름이면 예외가 발생합니다.")
    public BaseResDto<FaqCategoryCommandResponse> updateCategory(
            @PathVariable String categoryCode,
            @Valid @RequestBody UpdateFaqCategoryRequest request) {
        return BaseResDto.success(faqAdminUseCase.updateCategory(categoryCode, request));
    }

    @DeleteMapping("/faq-categories/{categoryCode}")
    @Operation(
            summary = "FAQ 카테고리 삭제",
            description = "지정한 FAQ 카테고리를 삭제합니다. "
                    + "DB FK ON DELETE CASCADE에 의해 하위 FAQ도 함께 삭제됩니다.")
    public BaseResDto<Void> deleteCategory(@PathVariable String categoryCode) {
        faqAdminUseCase.deleteCategory(categoryCode);
        return BaseResDto.success();
    }

    @PostMapping("/faqs")
    @Operation(
            summary = "FAQ 등록",
            description = "FAQ를 등록합니다. "
                    + "질문과 답변은 trim 후 저장하며, 질문 중복은 허용합니다. "
                    + "faqCategoryCode가 존재하지 않으면 예외가 발생합니다.")
    public BaseResDto<FaqCommandResponse> createFaq(@Valid @RequestBody CreateFaqRequest request) {
        return BaseResDto.success(faqAdminUseCase.createFaq(request));
    }

    @PutMapping("/faqs/{faqId}")
    @Operation(
            summary = "FAQ 수정",
            description = "지정한 FAQ를 수정합니다. "
                    + "카테고리 변경도 가능하며, faqId 또는 faqCategoryCode가 없으면 예외가 발생합니다.")
    public BaseResDto<FaqCommandResponse> updateFaq(
            @PathVariable Long faqId,
            @Valid @RequestBody UpdateFaqRequest request) {
        return BaseResDto.success(faqAdminUseCase.updateFaq(faqId, request));
    }

    @DeleteMapping("/faqs/{faqId}")
    @Operation(
            summary = "FAQ 삭제",
            description = "지정한 FAQ를 삭제합니다. 존재하지 않는 faqId면 예외가 발생합니다.")
    public BaseResDto<Void> deleteFaq(@PathVariable Long faqId) {
        faqAdminUseCase.deleteFaq(faqId);
        return BaseResDto.success();
    }
}
