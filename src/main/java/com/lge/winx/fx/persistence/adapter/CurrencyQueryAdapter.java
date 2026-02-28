package com.lge.winx.fx.persistence.adapter;

import com.lge.winx.fx.persistence.entity.Currency;
import com.lge.winx.fx.persistence.port.CurrencyQueryPort;
import com.lge.winx.fx.persistence.repository.CurrencyJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class CurrencyQueryAdapter implements CurrencyQueryPort {

    private final CurrencyJpaRepository currencyJpaRepository;

    @Override
    public List<Currency> findActiveCurrencies() {
        return currencyJpaRepository.findAllByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public Optional<Currency> findByCode(String code) {
        return currencyJpaRepository.findById(code);
    }
}
