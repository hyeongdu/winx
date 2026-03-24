package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.NodeStaffingUserQuerydslRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeStaffingUserQueryAdapter implements NodeStaffingUserQueryPort {

    private final NodeStaffingUserQuerydslRepository nodeStaffingUserQuerydslRepository;

    @Override
    public List<UserStaffingDto> findCandidatesByBusinessId(Long businessId, String lang) {
        return nodeStaffingUserQuerydslRepository.findCandidatesByBusinessId(businessId, lang);
    }

    @Override
    public List<UserStaffingDto> findUsersByBusinessIdAndUserIds(Long businessId, List<Long> userIds, String lang) {
        return nodeStaffingUserQuerydslRepository.findUsersByBusinessIdAndUserIds(businessId, userIds, lang);
    }
}
