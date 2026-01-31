package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.persistence.port.UserBusinessCandidateQueryPort;
import com.lge.winx.account.access.persistence.query.UserBusinessCandidateQuerydslRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserBusinessCandidateQueryAdapter implements UserBusinessCandidateQueryPort {

    private final UserBusinessCandidateQuerydslRepository userBusinessCandidateQuerydslRepository;

    @Override
    public List<UserBusinessContextDto> findCandidates(Long businessId, List<Long> excludedUserIds) {
        return userBusinessCandidateQuerydslRepository.findCandidates(businessId, excludedUserIds);
    }
}
