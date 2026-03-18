package com.lge.winx.content.faq.persistence.adapter;

import com.lge.winx.content.faq.persistence.entity.Faq;
import com.lge.winx.content.faq.persistence.port.FaqQueryPort;
import com.lge.winx.content.faq.persistence.repository.FaqJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FaqQueryAdapter implements FaqQueryPort {

    private final FaqJpaRepository faqJpaRepository;

    @Override
    public List<Faq> findAllOrdered() {
        return faqJpaRepository.findAllByOrderByRegDtmAscIdAsc();
    }

    @Override
    public List<Faq> findAllByCategoryCode(String categoryCode) {
        return faqJpaRepository.findAllByFaqCategoryCodeOrderByRegDtmAscIdAsc(categoryCode);
    }

    @Override
    public Optional<Faq> findById(Long faqId) {
        return faqJpaRepository.findById(faqId);
    }
}
