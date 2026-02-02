package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeOwnerContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeOwnerContextQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InitiativeOwnerContextQueryService implements InitiativeOwnerContextQueryUseCase {

    private final InitiativeOwnerContextQueryPort initiativeOwnerContextQueryPort;

    @Override
    public InitiativeOwnerContextDto getOwnerContext(Long initiativeId) {
        return initiativeOwnerContextQueryPort.findOwnerContextByInitiativeId(initiativeId)
                .orElseThrow(() -> new CustomApiException(
                        BaseErrorCode.NODE_INITIATIVE_NOT_FOUND,
                        "Initiative not found: " + initiativeId));
    }
}