package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import java.util.List;

public interface NodeStaffingUserQueryPort {
    List<UserStaffingDto> findCandidatesByBusinessId(Long businessId, String lang);

    List<UserStaffingDto> findUsersByBusinessIdAndUserIds(Long businessId, List<Long> userIds, String lang);
}
