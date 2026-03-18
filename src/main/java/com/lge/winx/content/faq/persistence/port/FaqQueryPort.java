package com.lge.winx.content.faq.persistence.port;

import com.lge.winx.content.faq.persistence.entity.Faq;
import java.util.List;
import java.util.Optional;

public interface FaqQueryPort {

    List<Faq> findAllOrdered();

    List<Faq> findAllByCategoryCode(String categoryCode);

    Optional<Faq> findById(Long faqId);
}
