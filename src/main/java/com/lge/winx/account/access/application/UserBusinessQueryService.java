package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.port.UserBusinessQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserBusinessQueryService implements UserBusinessQueryUseCase {

    private final UserBusinessQueryPort userBusinessQueryPort;

    @Override
    public List<Long> getActiveBusinessIdsByUserId(Long userId) {
        return userBusinessQueryPort.findActiveBusinessIdsByUserId(userId);
    }
}
