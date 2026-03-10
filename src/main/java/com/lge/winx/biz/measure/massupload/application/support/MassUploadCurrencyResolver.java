package com.lge.winx.biz.measure.massupload.application.support;

import java.util.regex.Pattern;

/**
 * Mass Upload 엑셀 Currency 셀 값 → 시스템 통화 코드 변환.
 * <p>예: "KRW(백만원)" → "KRW", "USD" → "USD". 영문 단일 필드(Currency)는 괄호 등 접미어 제거 후 3자리 코드로 반환.</p>
 */
public final class MassUploadCurrencyResolver {

    private static final Pattern CODE_PREFIX = Pattern.compile("^([A-Za-z]{3}).*");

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
}
