package com.lge.winx.content.faq.persistence.adapter;

import com.lge.winx.content.faq.persistence.entity.FaqCategory;
import com.lge.winx.content.faq.persistence.port.FaqCategoryQueryPort;
import com.lge.winx.content.faq.persistence.repository.FaqCategoryJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FaqCategoryQueryAdapter implements FaqCategoryQueryPort {

    private final FaqCategoryJpaRepository faqCategoryJpaRepository;

    @Override
    public List<FaqCategory> findAllOrdered() {
        return faqCategoryJpaRepository.findAllByOrderByRegDtmAscCodeAsc();
    }

    @Override
    public Optional<FaqCategory> findById(String categoryCode) {
        return faqCategoryJpaRepository.findById(categoryCode);
    }

    @Override
    public Optional<FaqCategory> findTopByCodePrefix(String prefix) {
        return faqCategoryJpaRepository.findTopByCodeStartingWithOrderByCodeDesc(prefix);
    }

    @Override
    public boolean existsByName(String name) {
        return faqCategoryJpaRepository.existsByName(name);
    }

    @Override
    public boolean existsByNameAndCodeNot(String name, String code) {
        return faqCategoryJpaRepository.existsByNameAndCodeNot(name, code);
    }

    @Override
    public boolean existsById(String categoryCode) {
        return faqCategoryJpaRepository.existsById(categoryCode);
    }
}
