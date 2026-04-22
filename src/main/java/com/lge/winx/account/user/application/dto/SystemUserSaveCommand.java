package com.lge.winx.account.user.application.dto;

import java.time.LocalDateTime;

/**
 * system_user 저장에 필요한 데이터 묶음이다.
 *
 * @param userCode 사용자 코드
 * @param name 사용자명
 * @param email 이메일
 * @param employeeNumber 사번
 * @param departmentCode 부서 코드
 * @param legalEntityCode 법인 코드
 * @param positionCode 직급 코드
 * @param isActive 활성 여부
 * @param regId 등록자 ID
 * @param regDtm 등록 일시
 * @param updId 수정자 ID
 * @param updDtm 수정 일시
 */
public record SystemUserSaveCommand(
        String userCode,
        String name,
        String email,
        String employeeNumber,
        String departmentCode,
        String legalEntityCode,
        String positionCode,
        Boolean isActive,
        String regId,
        LocalDateTime regDtm,
        String updId,
        LocalDateTime updDtm
) {
}
