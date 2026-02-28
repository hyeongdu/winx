package com.lge.winx.fx.persistence.repository;

import com.lge.winx.fx.persistence.entity.Currency;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CurrencyJpaRepository extends JpaRepository<Currency, String> {

    List<Currency> findAllByIsActiveTrueOrderBySortOrderAsc();
}
