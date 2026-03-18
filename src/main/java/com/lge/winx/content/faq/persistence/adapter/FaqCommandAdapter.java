package com.lge.winx.content.faq.persistence.adapter;

import com.lge.winx.content.faq.persistence.entity.Faq;
import com.lge.winx.content.faq.persistence.port.FaqCommandPort;
import com.lge.winx.content.faq.persistence.repository.FaqJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FaqCommandAdapter implements FaqCommandPort {

    private final FaqJpaRepository faqJpaRepository;

    @Override
    public Faq save(Faq faq) {
        return faqJpaRepository.save(faq);
    }

    @Override
    public void delete(Faq faq) {
        faqJpaRepository.delete(faq);
    }
}
