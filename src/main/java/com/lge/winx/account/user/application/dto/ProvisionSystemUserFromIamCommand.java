package com.lge.winx.account.user.application.dto;

/**
 * IAM 원천 데이터를 기준으로 LGUser와 system_user를 함께 생성할 때 필요한 입력값이다.
 *
 * @param userCode 생성 대상 사용자 코드
 * @param email 생성 대상 이메일
 * @param actorId 등록/수정 이력을 남길 작업자 ID
 */
public record ProvisionSystemUserFromIamCommand(
        String userCode,
        String email,
        String actorId
) {
}
