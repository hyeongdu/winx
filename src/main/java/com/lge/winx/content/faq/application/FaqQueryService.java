package com.lge.winx.content.faq.application;

import com.lge.winx.content.faq.api.dto.FaqCategoryGroupResponse;
import com.lge.winx.content.faq.api.dto.FaqCategoryListResponse;
import com.lge.winx.content.faq.api.dto.FaqCategoryOptionResponse;
import com.lge.winx.content.faq.api.dto.FaqItemResponse;
import com.lge.winx.content.faq.api.dto.FaqListResponse;
import com.lge.winx.content.faq.application.port.FaqQueryUseCase;
import com.lge.winx.content.faq.persistence.entity.Faq;
import com.lge.winx.content.faq.persistence.entity.FaqCategory;
import com.lge.winx.content.faq.persistence.port.FaqCategoryQueryPort;
import com.lge.winx.content.faq.persistence.port.FaqQueryPort;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FaqQueryService implements FaqQueryUseCase {

    private final FaqCategoryQueryPort faqCategoryQueryPort;
    private final FaqQueryPort faqQueryPort;

    @Override
    public FaqListResponse getFaqList() {
        // categories must be ordered by reg_dtm asc, code asc
        List<FaqCategory> categories = faqCategoryQueryPort.findAllOrdered();
        // faqs must be ordered by reg_dtm asc, id asc
        List<Faq> faqs = faqQueryPort.findAllOrdered();

        Map<String, FaqCategoryGroupResponse> grouped = new LinkedHashMap<>();
        for (FaqCategory category : categories) {
            grouped.put(category.getCode(), FaqCategoryGroupResponse.of(
                    category.getCode(),
                    category.getName(),
                    new ArrayList<>()));
        }

        for (Faq faq : faqs) {
            FaqCategoryGroupResponse group = grouped.get(faq.getFaqCategoryCode());
            if (group == null) {
                continue;
            }
            group.getFaqs().add(FaqItemResponse.of(
                    faq.getId(),
                    faq.getQuestion(),
                    faq.getAnswer(),
                    faq.getRegDtm(),
                    faq.getUpdDtm()));
        }

        return FaqListResponse.of(new ArrayList<>(grouped.values()));
    }

    @Override
    public FaqCategoryListResponse getAdminCategoryList() {
        List<FaqCategoryOptionResponse> categories = faqCategoryQueryPort.findAllOrdered().stream()
                .map(category -> FaqCategoryOptionResponse.of(category.getCode(), category.getName()))
                .toList();
        return FaqCategoryListResponse.of(categories);
    }
}
