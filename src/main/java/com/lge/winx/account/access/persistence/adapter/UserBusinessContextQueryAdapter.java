package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.persistence.port.UserBusinessContextQueryPort;
import com.lge.winx.account.access.persistence.query.UserBusinessContextQuerydslRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserBusinessContextQueryAdapter implements UserBusinessContextQueryPort {

    private final UserBusinessContextQuerydslRepository userBusinessContextQuerydslRepository;

    @Override
    public Optional<UserBusinessContextDto> findContext(Long userId, Long businessId) {
        return userBusinessContextQuerydslRepository.findContext(userId, businessId);
    }
}
