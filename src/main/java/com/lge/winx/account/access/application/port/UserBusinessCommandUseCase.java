package com.lge.winx.account.access.application.port;

public interface UserBusinessCommandUseCase {
    void assignRole(Long userId, Long businessId, String roleCode, String regId);
}
