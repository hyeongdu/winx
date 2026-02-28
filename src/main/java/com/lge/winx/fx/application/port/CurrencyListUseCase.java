package com.lge.winx.fx.application.port;

import com.lge.winx.fx.api.dto.CurrencyResponse;
import java.util.List;

public interface CurrencyListUseCase {

    List<CurrencyResponse> getCurrencyList(String lang);
}
