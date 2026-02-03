package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.persistence.port.TempInitiativeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.query.TempInitiativeContextQuerydslRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class TempInitiativeContextQueryAdapter implements TempInitiativeContextQueryPort {

    private final TempInitiativeContextQuerydslRepository tempInitiativeContextQuerydslRepository;

    @Override
    public Optional<InitiativeContextDto> findTempContextByBusinessId(Long businessId) {
        return tempInitiativeContextQuerydslRepository.findTempContextByBusinessId(businessId);
    }
}
