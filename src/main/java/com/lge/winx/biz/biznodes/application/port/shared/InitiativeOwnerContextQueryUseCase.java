package com.lge.winx.biz.biznodes.application.port.shared;

import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;

public interface InitiativeOwnerContextQueryUseCase {
    InitiativeOwnerContextDto getOwnerContext(Long initiativeId);
}