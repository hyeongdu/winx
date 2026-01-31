package com.lge.winx.biz.measure.approval.persistence.port;

import java.util.Optional;

/**
 * UserBusiness 역할 조회 Port (다른 개발자 구현 예정).
 * userId와 businessId로 roleCode를 조회하여 사용자의 사업부 역할을 판별 (PMO 대리 승인 등).
 */
public interface UserBusinessRoleQueryPort {

    Optional<String> findRoleCode(String userId, Long businessId);
}
