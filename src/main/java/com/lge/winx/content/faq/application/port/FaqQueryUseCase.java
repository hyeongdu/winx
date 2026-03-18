package com.lge.winx.content.faq.application.port;

import com.lge.winx.content.faq.api.dto.FaqCategoryListResponse;
import com.lge.winx.content.faq.api.dto.FaqListResponse;

public interface FaqQueryUseCase {

    FaqListResponse getFaqList();

    FaqCategoryListResponse getAdminCategoryList();
}
