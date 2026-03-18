package com.lge.winx.content.faq.application.port;

import com.lge.winx.content.faq.api.dto.CreateFaqCategoryRequest;
import com.lge.winx.content.faq.api.dto.CreateFaqRequest;
import com.lge.winx.content.faq.api.dto.FaqCategoryCommandResponse;
import com.lge.winx.content.faq.api.dto.FaqCommandResponse;
import com.lge.winx.content.faq.api.dto.UpdateFaqCategoryRequest;
import com.lge.winx.content.faq.api.dto.UpdateFaqRequest;

public interface FaqAdminUseCase {

    FaqCategoryCommandResponse createCategory(CreateFaqCategoryRequest request);

    FaqCategoryCommandResponse updateCategory(String categoryCode, UpdateFaqCategoryRequest request);

    void deleteCategory(String categoryCode);

    FaqCommandResponse createFaq(CreateFaqRequest request);

    FaqCommandResponse updateFaq(Long faqId, UpdateFaqRequest request);

    void deleteFaq(Long faqId);
}
