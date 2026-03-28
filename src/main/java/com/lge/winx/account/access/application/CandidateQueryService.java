package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.access.persistence.port.UserAuthorityStaffingQueryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CandidateQueryService implements CandidateQueryUseCase {

    private final UserAuthorityStaffingQueryPort userAuthorityStaffingQueryPort;

    @Override
    public List<UserStaffingCandidateDto> getCandidates(Long businessId, CandidateType candidateType, String lang) {
        if (candidateType.isExactMatch()) {
            return userAuthorityStaffingQueryPort.findExactRoleCandidates(businessId, candidateType, lang);
        }
        return userAuthorityStaffingQueryPort.findEligibleCandidates(businessId, candidateType, lang);
    }

    @Override
    public boolean isEligibleForStaffing(Long userId, Long businessId, CandidateType candidateType) {
        return userAuthorityStaffingQueryPort.existsEligibleUser(userId, businessId, candidateType);
    }

}
