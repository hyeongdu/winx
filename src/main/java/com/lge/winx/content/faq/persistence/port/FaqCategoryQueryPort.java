package com.lge.winx.content.faq.persistence.port;

import com.lge.winx.content.faq.persistence.entity.FaqCategory;
import java.util.List;
import java.util.Optional;

public interface FaqCategoryQueryPort {

    List<FaqCategory> findAllOrdered();

    Optional<FaqCategory> findById(String categoryCode);

    Optional<FaqCategory> findTopByCodePrefix(String prefix);

    boolean existsByName(String name);

    boolean existsByNameAndCodeNot(String name, String code);

    boolean existsById(String categoryCode);
}
