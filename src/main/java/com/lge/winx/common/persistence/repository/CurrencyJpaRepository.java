package com.lge.winx.common.persistence.repository;

import com.lge.winx.common.persistence.entity.Currency;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CurrencyJpaRepository extends JpaRepository<Currency, String> {

    List<Currency> findAllByIsActiveTrueOrderBySortOrderAsc();
}
