package com.lge.winx.iam.application.dto;

/**
 * LGUser 저장에 필요한 데이터 묶음이다.
 *
 * @param userCode 사용자 코드
 * @param ssoUserId SSO 사용자 ID
 * @param employeeNo 사번
 * @param useFlag 사용 여부
 */
public record LGUserSaveCommand(
        String userCode,
        String ssoUserId,
        String employeeNo,
        String useFlag
) {
}
