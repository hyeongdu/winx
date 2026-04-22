package com.lge.winx.iam.application.port;

import com.lge.winx.iam.persistence.entity.IamUser;
import java.util.List;
import java.util.Optional;

public interface IamUserQueryUseCase {

    /**
     * IAM 사용자 테이블에서 ssoId 기준 최신 사용자 정보를 조회한다.
     * 주로 내부 system_user/LGUser 신규 생성 시 원천 사용자 정보를 가져오는 용도로 사용한다.
     *
     * @param ssoId 조회 대상 SSO ID
     * @return 최신 IAM 사용자 정보. 없으면 empty
     */
    Optional<IamUser> findLatestBySsoId(String ssoId);

    List<IamUser> findByProcFlag(String procFlag);

    int updateProcFlagBySfUserIds(List<String> sfUserIds, String procFlag);
}
