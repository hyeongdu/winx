package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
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
                .orElseThrow(() -> new CustomApiException(
                        BaseErrorCode.NODE_INITIATIVE_NOT_FOUND,
                        "Initiative not found: " + initiativeId));
    }
}
