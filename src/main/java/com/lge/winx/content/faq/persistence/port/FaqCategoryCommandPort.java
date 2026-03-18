package com.lge.winx.content.faq.persistence.port;

import com.lge.winx.content.faq.persistence.entity.FaqCategory;

public interface FaqCategoryCommandPort {

    FaqCategory saveAndFlush(FaqCategory faqCategory);

    void flush();

    void delete(FaqCategory faqCategory);
}
