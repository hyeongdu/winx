package com.lge.winx.fx.api;

import com.lge.winx.fx.api.dto.CurrencyResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.api.dto.FxRateManageBusinessCommandRequest;
import com.lge.winx.fx.api.dto.FxRateManageBusinessQueryRequest;
import com.lge.winx.fx.api.dto.FxRateManageCompanyCommandRequest;
import com.lge.winx.fx.api.dto.FxRateManageCompanyQueryRequest;
import com.lge.winx.fx.api.dto.FxRateManageQueryResponse;
import com.lge.winx.fx.application.port.CurrencyListUseCase;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import com.lge.winx.fx.application.port.FxRateManageBusinessCommandUseCase;
import com.lge.winx.fx.application.port.FxRateManageBusinessQueryUseCase;
import com.lge.winx.fx.application.port.FxRateManageCompanyCommandUseCase;
import com.lge.winx.fx.application.port.FxRateManageCompanyQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.web.bind.annotation.*;

@Tag(name = "V2 FX Currency", description = "V2 통화·환율 조회 API")
@RestController
@RequestMapping("/v2/fx")
@RequiredArgsConstructor
public class FxQueryController {

    private final CurrencyListUseCase currencyListUseCase;
    private final ExchangeRateQueryUseCase exchangeRateQueryUseCase;
    private final FxRateManageCompanyQueryUseCase fxRateManageCompanyQueryUseCase;
    private final FxRateManageBusinessQueryUseCase fxRateManageBusinessQueryUseCase;
    private final FxRateManageCompanyCommandUseCase fxRateManageCompanyCommandUseCase;
    private final FxRateManageBusinessCommandUseCase fxRateManageBusinessCommandUseCase;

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

    @Operation(summary = "FX Rate 관리 조회 (전체사업)", description = "FX Rate 관리 화면용. 전사(전체 사업) 환율. 4개 통화쌍(USD→KRW, EUR→KRW, KRW→USD, KRW→EUR) 연도별 월별. 권한 검사: 전체 사용자 조회 등.")
    @GetMapping("/exchange-rate/manage/all")
    public BaseResDto<FxRateManageQueryResponse> getExchangeRatesForManageCompany(
            @ParameterObject @Valid FxRateManageCompanyQueryRequest request) {
        return BaseResDto.success(fxRateManageCompanyQueryUseCase.getManageRates(request));
    }

    @Operation(summary = "FX Rate 관리 조회 (해당 사업)", description = "FX Rate 관리 화면용. 해당 사업 환율(없으면 전사 fallback). 4개 통화쌍 연도별 월별. 권한 검사: 해당 사업 접근 권한 적용.")
    @GetMapping("/exchange-rate/manage/business")
    public BaseResDto<FxRateManageQueryResponse> getExchangeRatesForManageBusiness(
            @ParameterObject @Valid FxRateManageBusinessQueryRequest request) {
        return BaseResDto.success(fxRateManageBusinessQueryUseCase.getManageRates(request));
    }

    @Operation(summary = "FX Rate 관리 저장 (전체사업)", description = "id 있으면 UPDATE, 없으면 INSERT. 통화쌍은 USD-KRW, EUR-KRW, KRW-USD, KRW-EUR만 허용. exchangeType은 01 고정.")
    @PostMapping("/exchange-rate/manage/all")
    public BaseResDto<FxRateManageQueryResponse> saveManageRatesCompany(
            @RequestBody @Valid FxRateManageCompanyCommandRequest request) {
        return BaseResDto.success(fxRateManageCompanyCommandUseCase.saveManageRates(request));
    }

    @Operation(summary = "FX Rate 관리 저장 (해당 사업)", description = "id 있으면 UPDATE, 없으면 INSERT. 통화쌍은 USD-KRW, EUR-KRW, KRW-USD, KRW-EUR만 허용. exchangeType은 01 고정.")
    @PostMapping("/exchange-rate/manage/business")
    public BaseResDto<FxRateManageQueryResponse> saveManageRatesBusiness(
            @RequestBody @Valid FxRateManageBusinessCommandRequest request) {
        return BaseResDto.success(fxRateManageBusinessCommandUseCase.saveManageRates(request));
    }
}
