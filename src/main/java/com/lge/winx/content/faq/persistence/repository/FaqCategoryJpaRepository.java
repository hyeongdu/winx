package com.lge.winx.content.faq.persistence.repository;

import com.lge.winx.content.faq.persistence.entity.FaqCategory;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaqCategoryJpaRepository extends JpaRepository<FaqCategory, String> {

    List<FaqCategory> findAllByOrderByRegDtmAscCodeAsc();

    Optional<FaqCategory> findTopByCodeStartingWithOrderByCodeDesc(String prefix);

    boolean existsByName(String name);

    boolean existsByNameAndCodeNot(String name, String code);
}
