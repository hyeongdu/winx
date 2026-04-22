package com.lge.winx.account.user.application.port;

import com.lge.winx.account.user.application.dto.ProvisionSystemUserFromIamCommand;
import com.lge.winx.account.user.persistence.entity.User;

public interface SystemUserProvisioningUseCase {

    /**
     * IAM 원천 데이터를 기준으로 LGUser와 system_user를 함께 생성한다.
     * 내부적으로 공통 마스터(부서/법인/직급) 동기화까지 수행한 뒤, 최종 system_user를 반환한다.
     *
     * @param command IAM 기준 사용자 생성에 필요한 입력값
     * @return 생성된 system_user 엔티티
     */
    User provisionFromIam(ProvisionSystemUserFromIamCommand command);
}
