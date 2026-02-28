package com.lge.winx.fx.application;

import com.lge.winx.fx.api.dto.CurrencyResponse;
import com.lge.winx.fx.application.port.CurrencyListUseCase;
import com.lge.winx.fx.persistence.entity.Currency;
import com.lge.winx.fx.persistence.port.CurrencyQueryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CurrencyListService implements CurrencyListUseCase {

    private static final String LANG_EN = "en";

    private final CurrencyQueryPort currencyQueryPort;

    @Override
    public List<CurrencyResponse> getCurrencyList(String lang) {
        return currencyQueryPort.findActiveCurrencies().stream()
                .map(e -> toCurrencyResponse(e, lang))
                .toList();
    }

    private boolean isEnglish(String lang) {
        return lang != null && lang.toLowerCase().startsWith(LANG_EN);
    }

    private String resolveName(String name, String nameEn, String lang) {
        if (isEnglish(lang) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name != null ? name : "";
    }

    private CurrencyResponse toCurrencyResponse(Currency e, String lang) {
        return CurrencyResponse.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .description(e.getDescription())
                .sortOrder(e.getSortOrder())
                .defaultExchangeRate(e.getDefaultExchangeRate())
                .build();
    }
}
