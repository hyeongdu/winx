package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.enums.CandidateType;
import java.util.List;

public interface CandidateQueryUseCase {
    List<UserBusinessContextDto> getCandidates(Long businessId, CandidateType candidateType, String lang);
}
