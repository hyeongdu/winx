package com.lge.winx.account.access.application.port;

import java.util.Optional;

public interface UserBusinessRoleQueryUseCase {
    /**
     * UserBusiness 역할 조회용 UseCase.
     * userId와 businessId로 roleCode를 조회하여 사용자의 사업부 역할을 판별
     */
    Optional<String> findRoleCode(Long userId, Long businessId);

    boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel);
}
