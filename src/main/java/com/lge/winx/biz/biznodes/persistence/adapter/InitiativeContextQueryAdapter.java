package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.InitiativeContextQuerydslRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class InitiativeContextQueryAdapter implements InitiativeContextQueryPort {

    private final InitiativeContextQuerydslRepository initiativeContextQuerydslRepository;

    @Override
    public Optional<InitiativeContextDto> findContextByInitiativeId(Long initiativeId) {
        return initiativeContextQuerydslRepository.findContextByInitiativeId(initiativeId);
    }

    @Override
    public Map<Long, InitiativeContextDto> findContextsByInitiativeIds(List<Long> initiativeIds) {
        return initiativeContextQuerydslRepository.findContextsByInitiativeIds(initiativeIds);
    }

    @Override
    public List<Long> findInitiativeIdsByNode(Long businessId, Long moduleId, Long workstreamId, Long projectId, Long initiativeId) {
        return initiativeContextQuerydslRepository.findInitiativeIdsByNode(businessId, moduleId, workstreamId, projectId, initiativeId);
    }
}
