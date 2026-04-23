package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.AuthorityAttributeInfo;

public interface AuthorityQueryUseCase {

    /**
     * responsibilityCode 기준으로 AUTHORITY의 속성 정보를 조회한다.
     * USER_AUTHORITY 이력 적재 시 AUTHORITY의 attribute/responsibilityName 값을 그대로 복사할 때 사용한다.
     *
     * @param responsibilityCode 사업 코드 + 역할 코드 조합의 권한 코드
     * @return AUTHORITY의 attribute6, attribute8, attribute10, responsibilityName 값
     */
    AuthorityAttributeInfo getAuthorityAttributeInfoByResponsibilityCode(String responsibilityCode);
}
