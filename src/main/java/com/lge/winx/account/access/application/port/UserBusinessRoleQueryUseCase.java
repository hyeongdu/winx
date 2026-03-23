package com.lge.winx.account.access.application.port;

import java.util.Optional;

public interface UserBusinessRoleQueryUseCase {
    /**
     * 사용자-사업 기준 roleCode 조회용 UseCase.
     * userId와 businessId로 roleCode를 조회하여 사용자의 사업 내 역할을 확인합니다.
     */
    Optional<String> findRoleCode(Long userId, Long businessId);

    boolean isSystemAdmin(Long userId);

    boolean isEligibleForStaffing(Long userId, Long businessId, int minRoleLevel);
}
