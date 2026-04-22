package com.lge.winx.iam.application.dto;

/**
 * IAM USER_AUTHORITY 테이블에 적재할 사용자 권한 이력 데이터이다.
 *
 * @param userCode 사용자 고유 코드
 * @param employeeNumber 사용자 사번
 * @param responsibilityCode 사업 코드 + 역할 코드 조합의 권한 코드
 * @param responsibilityOptionCode 권한이 속한 사업 코드
 * @param useFlag 권한 사용 여부
 * @param remarks 권한 등록/수정/삭제 시 저장할 비고
 */
public record UserAuthoritySaveCommand(
        String userCode,
        String employeeNumber,
        String responsibilityCode,
        String responsibilityOptionCode,
        String useFlag,
        String remarks
) {
}
