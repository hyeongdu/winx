package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import com.lge.winx.account.access.enums.CandidateType;
import java.util.List;

public interface CandidateQueryUseCase {
    List<UserStaffingCandidateDto> getCandidates(Long businessId, CandidateType candidateType, String lang);

    boolean isEligibleForStaffing(Long userId, Long businessId, CandidateType candidateType);
}
