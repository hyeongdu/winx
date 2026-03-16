package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.port.UserBusinessCommandUseCase;
import com.lge.winx.account.access.persistence.entity.UserBusiness;
import com.lge.winx.account.access.persistence.repository.UserBusinessRepository;
import com.lge.winx.shared.AppClock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class UserBusinessCommandService implements UserBusinessCommandUseCase {

    private final UserBusinessRepository userBusinessRepository;

    @Override
    public void assignRole(Long userId, Long businessId, String roleCode, String regId) {
        userBusinessRepository.save(UserBusiness.create(
                userId,
                businessId,
                roleCode,
                regId,
                AppClock.nowDateTime()));
    }
}
