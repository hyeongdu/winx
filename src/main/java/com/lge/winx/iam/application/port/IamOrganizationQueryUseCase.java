package com.lge.winx.iam.application.port;

import com.lge.winx.iam.persistence.entity.IamOrganization;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface IamOrganizationQueryUseCase {

    /**
     * IAM 조직 테이블에서 organizationId 기준 최신 조직 정보를 조회한다.
     * 주로 IAM 사용자 정보와 연결된 부서/법인 매핑에 필요한 원천 데이터를 가져오는 용도로 사용한다.
     *
     * @param organizationId 조회 대상 조직 ID
     * @return 최신 IAM 조직 정보. 없으면 empty
     */
    Optional<IamOrganization> findLatestByOrganizationId(String organizationId);

    List<IamOrganization> findByOrganizationIdIn(Collection<String> organizationIds);
}
