package com.lge.winx.account.access.application.dto;

/**
 * AUTHORITY 테이블에서 USER_AUTHORITY 적재 시 함께 복사해야 하는 속성 값 묶음이다.
 *
 * @param attribute6 AUTHORITY.attribute6 값
 * @param attribute8 AUTHORITY.attribute8 값
 * @param attribute10 AUTHORITY.attribute10 값
 * @param responsibilityName AUTHORITY.responsibility_name 값
 */
public record AuthorityAttributeInfo(
        String attribute6,
        String attribute8,
        String attribute10,
        String responsibilityName
) {
}
