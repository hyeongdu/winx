package com.lge.winx.account.access.persistence.port;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import java.util.List;

public interface UserBusinessCandidateQueryPort {
    List<UserBusinessContextDto> findCandidates(Long businessId, List<Long> excludedUserIds);
}
