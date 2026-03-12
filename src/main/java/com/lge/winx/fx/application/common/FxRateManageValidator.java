package com.lge.winx.fx.application.common;

import com.lge.winx.fx.api.dto.FxRateManageItemRequest;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * FX Rate 관리 허용 통화쌍 검증.
 * 조회·수정 공통: USD→KRW, EUR→KRW, KRW→USD, KRW→EUR 만 허용.
 */
@Component
public class FxRateManageValidator {

    private static final String DEFAULT_EXCHANGE_TYPE = "01";

    private static final Set<CurrencyPair> ALLOWED_PAIRS = Set.of(
            new CurrencyPair(CurrencyCode.USD.getCode(), CurrencyCode.KRW.getCode()),
            new CurrencyPair(CurrencyCode.EUR.getCode(), CurrencyCode.KRW.getCode()),
            new CurrencyPair(CurrencyCode.KRW.getCode(), CurrencyCode.USD.getCode()),
            new CurrencyPair(CurrencyCode.KRW.getCode(), CurrencyCode.EUR.getCode()));

    /** 조회 순서: USD→KRW, EUR→KRW, KRW→USD, KRW→EUR */
    private static final List<CurrencyPair> MANAGED_PAIRS_ORDERED = List.of(
            new CurrencyPair(CurrencyCode.USD.getCode(), CurrencyCode.KRW.getCode()),
            new CurrencyPair(CurrencyCode.EUR.getCode(), CurrencyCode.KRW.getCode()),
            new CurrencyPair(CurrencyCode.KRW.getCode(), CurrencyCode.USD.getCode()),
            new CurrencyPair(CurrencyCode.KRW.getCode(), CurrencyCode.EUR.getCode()));

    public static String getDefaultExchangeType() {
        return DEFAULT_EXCHANGE_TYPE;
    }

    /** 허용 통화쌍인지 검증. 아니면 IllegalArgumentException */
    public void validatePair(String fromCurrencyCode, String toCurrencyCode) {
        if (fromCurrencyCode == null || toCurrencyCode == null) {
            throw new IllegalArgumentException("fromCurrencyCode, toCurrencyCode는 필수입니다.");
        }
        CurrencyPair pair = new CurrencyPair(fromCurrencyCode.trim().toUpperCase(), toCurrencyCode.trim().toUpperCase());
        if (!ALLOWED_PAIRS.contains(pair)) {
            throw new IllegalArgumentException(
                    "허용되지 않은 통화쌍입니다. 허용: USD-KRW, EUR-KRW, KRW-USD, KRW-EUR (from=" + fromCurrencyCode + ", to=" + toCurrencyCode + ")");
        }
    }

    /**
     * 동일한 from→to 통화쌍 중복 불가 (예: KRW→USD가 두 번 있으면 예외).
     * 반대 방향(to→from)은 별도 쌍으로 허용 (KRW→USD와 USD→KRW 동시 가능).
     */
    public void validateNoDuplicatePairs(List<FxRateManageItemRequest> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        Set<CurrencyPair> seen = new HashSet<>();
        for (FxRateManageItemRequest item : items) {
            String from = item.getFromCurrencyCode() != null ? item.getFromCurrencyCode().trim().toUpperCase() : "";
            String to = item.getToCurrencyCode() != null ? item.getToCurrencyCode().trim().toUpperCase() : "";
            CurrencyPair pair = new CurrencyPair(from, to);
            if (!seen.add(pair)) {
                throw new IllegalArgumentException("통화쌍이 중복됩니다. from=" + from + ", to=" + to);
            }
        }
    }

    /** 조회용 순서 통화쌍 목록 */
    public List<CurrencyPair> getManagedPairsOrdered() {
        return MANAGED_PAIRS_ORDERED;
    }

    public record CurrencyPair(String from, String to) {}
}
