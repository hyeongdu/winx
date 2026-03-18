package com.lge.winx.content.faq.persistence.repository;

import com.lge.winx.content.faq.persistence.entity.Faq;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaqJpaRepository extends JpaRepository<Faq, Long> {

    List<Faq> findAllByOrderByRegDtmAscIdAsc();

    List<Faq> findAllByFaqCategoryCodeOrderByRegDtmAscIdAsc(String faqCategoryCode);
}
