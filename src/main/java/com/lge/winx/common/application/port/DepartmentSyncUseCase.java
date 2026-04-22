package com.lge.winx.common.application.port;

import com.lge.winx.common.persistence.entity.Department;

public interface DepartmentSyncUseCase {

    /**
     * IAM 등 외부 원천값을 기준으로 department 마스터를 단건 동기화한다.
     * 이름 기준으로 기존 데이터를 찾고, 있으면 최신 값으로 갱신하고 없으면 신규 생성한다.
     *
     * @param name 부서명
     * @param nameEn 영문 부서명
     * @param actorId 등록/수정 이력을 남길 작업자 ID
     * @return 동기화된 department 엔티티
     */
    Department sync(String name, String nameEn, String actorId);
}
