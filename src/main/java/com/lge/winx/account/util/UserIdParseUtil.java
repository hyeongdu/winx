package com.lge.winx.account.util;

/**
 * 사용자 ID 문자열 파싱 유틸.
 * 컨텍스트/API 등에서 오는 userId 문자열을 Long으로 안전하게 변환할 때 사용.
 */
public final class UserIdParseUtil {

    private UserIdParseUtil() {
    }

    /**
     * 문자열을 Long(사용자 ID)으로 파싱. null/빈값·숫자 아님 시 null 반환.
     *
     * @param value userId 문자열 (null 가능)
     * @return 파싱된 Long, 실패 시 null
     */
    public static Long parseLongOrNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
