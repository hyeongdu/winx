package com.lge.winx.account.access.application.port;

public interface MenuAccessPolicyUseCase {

    boolean isAccessibleMenu(Long userId, Long businessId, String menuCode);
}
