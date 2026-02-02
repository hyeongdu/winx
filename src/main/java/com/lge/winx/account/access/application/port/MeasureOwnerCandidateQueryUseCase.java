package com.lge.winx.account.access.application.port;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import java.util.List;

public interface MeasureOwnerCandidateQueryUseCase {
    List<UserBusinessContextDto> getCandidates(Long initiativeId, Long userId);
}
