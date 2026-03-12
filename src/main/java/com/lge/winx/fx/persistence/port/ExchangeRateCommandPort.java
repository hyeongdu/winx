package com.lge.winx.fx.persistence.port;

import com.lge.winx.fx.persistence.entity.ExchangeRate;
import java.util.Optional;

/**
 * 환율 저장 Port.
 */
public interface ExchangeRateCommandPort {

    Optional<ExchangeRate> findById(Long id);

    ExchangeRate save(ExchangeRate entity);
}
