package com.lge.winx.fx.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 통화 코드 (고정 enum).
 * 추후 currency 테이블과 동기화하는 방식으로 확장 예정.
 */
@Getter
@RequiredArgsConstructor
public enum CurrencyCode {

    KRW("KRW"),
    USD("USD"),
    EUR("EUR");

    private final String code;

    public static CurrencyCode fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String upper = code.trim().toUpperCase();
        for (CurrencyCode c : values()) {
            if (c.code.equals(upper)) {
                return c;
            }
        }
        throw new IllegalArgumentException("Unknown currency code: " + code);
    }
}
