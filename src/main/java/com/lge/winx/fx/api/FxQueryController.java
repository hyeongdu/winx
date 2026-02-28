package com.lge.winx.fx.api;

import com.lge.winx.fx.api.dto.CurrencyResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.CurrencyListUseCase;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 FX Currency", description = "V2 통화·환율 조회 API")
@RestController
@RequestMapping("/v2/fx")
@RequiredArgsConstructor
public class FxQueryController {

    private final CurrencyListUseCase currencyListUseCase;
    private final ExchangeRateQueryUseCase exchangeRateQueryUseCase;

    @Operation(summary = "통화 목록 조회", description = "통화 목록을 반환합니다. lang으로 한글/영문 명칭을 선택할 수 있습니다.")
    @GetMapping("/currency")
    public BaseResDto<List<CurrencyResponse>> getCurrencyList(
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko") @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        List<CurrencyResponse> result = currencyListUseCase.getCurrencyList(lang);
        return BaseResDto.success(result);
    }

    @Operation(summary = "환율 조회 (기간에 따른 - 환율 페이지에서 조회하는 api 아님)", description = "비즈니스 ID 기준 연도별·월별 환율을 반환합니다. nodeBusinessId는 필수입니다.")
    @GetMapping("/exchange-rate/by-period")
    public BaseResDto<ExchangeRateQueryResponse> getExchangeRatesByPeriod(
            @ParameterObject @Valid ExchangeRateQueryRequest request) {
        ExchangeRateQueryResponse result = exchangeRateQueryUseCase.getExchangeRates(request);
        return BaseResDto.success(result);
    }
}
