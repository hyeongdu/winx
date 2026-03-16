package com.lge.winx.biz.measure.massupload.application.support;

import java.math.BigDecimal;
import java.util.regex.Pattern;

/**
 * Mass Upload 엑셀 Currency 셀 값 → 시스템 통화 코드 변환.
 * <p>예: "KRW(백만원)" → "KRW", "USD" → "USD". 영문 단일 필드(Currency)는 괄호 등 접미어 제거 후 3자리 코드로 반환.</p>
 * <p>Potential 시트 금액은 통화별 단위로 입력됨: KRW(백만원)=1→100만원, USD(1,000)=1→1,000, EUR(1,000)=1→1,000.</p>
 */
public final class MassUploadCurrencyResolver {

    private static final Pattern CODE_PREFIX = Pattern.compile("^([A-Za-z]{3}).*");

    /** KRW(백만원): 시트 1 = 1,000,000원 */
    private static final BigDecimal MULTIPLIER_KRW = new BigDecimal("1000000");
    /** USD(1,000), EUR(1,000): 시트 1 = 1,000 */
    private static final BigDecimal MULTIPLIER_THOUSAND = new BigDecimal("1000");

    private MassUploadCurrencyResolver() {
    }

    /**
     * 엑셀 입력값을 통화 코드로 변환. null/blank면 null. "KRW(백만원)" 형태는 앞 3자리만 사용.
     *
     * @param cellValue 엑셀 셀 값 (예: KRW, KRW(백만원), USD)
     * @return 3자리 통화 코드 또는 null
     */
    public static String toCurrencyCode(String cellValue) {
        if (cellValue == null || cellValue.isBlank()) {
            return null;
        }
        String trimmed = cellValue.trim();
        if (trimmed.length() >= 3) {
            var matcher = CODE_PREFIX.matcher(trimmed);
            if (matcher.matches()) {
                return matcher.group(1).toUpperCase();
            }
        }
        return trimmed.length() == 3 ? trimmed.toUpperCase() : null;
    }

    /**
     * Potential 시트 금액 단위 배수. 시트에 입력된 값(1 등)에 곱하면 실제 저장 금액이 됨.
     * <ul>
     *   <li>KRW(백만원): 1 → 1,000,000</li>
     *   <li>USD(1,000), EUR(1,000): 1 → 1,000</li>
     *   <li>그 외: 1 (변환 없음)</li>
     * </ul>
     *
     * @param currencyCode Measure 통화 코드 (KRW, USD, EUR 등)
     * @return 배수 (null이거나 미지원 통화면 BigDecimal.ONE)
     */
    public static BigDecimal getPotentialAmountMultiplier(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return BigDecimal.ONE;
        }
        switch (currencyCode.toUpperCase()) {
            case "KRW":
                return MULTIPLIER_KRW;
            case "USD":
            case "EUR":
                return MULTIPLIER_THOUSAND;
            default:
                return BigDecimal.ONE;
        }
    }
}
