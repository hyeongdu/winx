package com.lge.winx.account.access.persistence.adapter;

import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.access.persistence.port.UserAuthorityStaffingQueryPort;
import com.lge.winx.account.access.persistence.query.UserAuthorityStaffingQueryRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class UserAuthorityStaffingQueryAdapter implements UserAuthorityStaffingQueryPort {

    private final UserAuthorityStaffingQueryRepository repository;

    @Override
    public List<UserStaffingCandidateDto> findEligibleCandidates(
            Long businessId,
            CandidateType candidateType,
            String lang
    ) {
        return repository.findEligibleCandidates(businessId, candidateType, lang);
    }

    @Override
    public boolean existsEligibleUser(
            Long userId,
            Long businessId,
            CandidateType candidateType
    ) {
        return repository.existsEligibleUser(userId, businessId, candidateType);
    }

    @Override
    public List<UserStaffingCandidateDto> findExactRoleCandidates(
            Long businessId,
            CandidateType candidateType,
            String lang
    ) {
        return repository.findExactRoleCandidates(businessId, candidateType, lang);
    }
}