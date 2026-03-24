package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.access.persistence.port.UserBusinessCandidateQueryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CandidateQueryService implements CandidateQueryUseCase {

    private final UserBusinessCandidateQueryPort userBusinessCandidateQueryPort;

    @Override
    public List<UserBusinessContextDto> getCandidates(Long businessId, CandidateType candidateType, String lang) {
        return userBusinessCandidateQueryPort.findCandidatesByMinimumRoleLevel(
                businessId,
                candidateType.getMinimumRole().getLevel(),
                lang);
    }
}
