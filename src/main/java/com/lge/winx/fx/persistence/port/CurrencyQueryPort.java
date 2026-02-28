package com.lge.winx.fx.persistence.port;

import com.lge.winx.fx.persistence.entity.Currency;
import java.util.List;
import java.util.Optional;

public interface CurrencyQueryPort {

    List<Currency> findActiveCurrencies();

    /** 통화 코드로 단건 조회 (기본 환율 Fallback용) */
    Optional<Currency> findByCode(String code);
}
