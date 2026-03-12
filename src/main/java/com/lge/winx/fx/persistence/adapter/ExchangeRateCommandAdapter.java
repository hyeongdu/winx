package com.lge.winx.fx.persistence.adapter;

import com.lge.winx.fx.persistence.entity.ExchangeRate;
import com.lge.winx.fx.persistence.port.ExchangeRateCommandPort;
import com.lge.winx.fx.persistence.repository.ExchangeRateJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ExchangeRateCommandAdapter implements ExchangeRateCommandPort {

    private final ExchangeRateJpaRepository exchangeRateJpaRepository;

    @Override
    public Optional<ExchangeRate> findById(Long id) {
        return exchangeRateJpaRepository.findById(id);
    }

    @Override
    public ExchangeRate save(ExchangeRate entity) {
        return exchangeRateJpaRepository.save(entity);
    }
}
