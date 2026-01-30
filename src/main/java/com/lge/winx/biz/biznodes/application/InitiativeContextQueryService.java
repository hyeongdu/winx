package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InitiativeContextQueryService implements InitiativeContextQueryUseCase {

    private final InitiativeContextQueryPort initiativeContextQueryPort;

    @Override
    public InitiativeContextDto getContext(Long initiativeId) {
        return initiativeContextQueryPort.findContextByInitiativeId(initiativeId)
                .orElseThrow(() -> new IllegalArgumentException("Initiative not found: " + initiativeId));
    }
}
