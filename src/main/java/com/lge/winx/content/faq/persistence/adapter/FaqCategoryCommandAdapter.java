package com.lge.winx.content.faq.persistence.adapter;

import com.lge.winx.content.faq.persistence.entity.FaqCategory;
import com.lge.winx.content.faq.persistence.port.FaqCategoryCommandPort;
import com.lge.winx.content.faq.persistence.repository.FaqCategoryJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FaqCategoryCommandAdapter implements FaqCategoryCommandPort {

    private final FaqCategoryJpaRepository faqCategoryJpaRepository;

    @Override
    public FaqCategory saveAndFlush(FaqCategory faqCategory) {
        return faqCategoryJpaRepository.saveAndFlush(faqCategory);
    }

    @Override
    public void flush() {
        faqCategoryJpaRepository.flush();
    }

    @Override
    public void delete(FaqCategory faqCategory) {
        faqCategoryJpaRepository.delete(faqCategory);
    }
}
