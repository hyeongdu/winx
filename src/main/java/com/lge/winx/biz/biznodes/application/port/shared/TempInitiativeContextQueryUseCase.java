package com.lge.winx.biz.biznodes.application.port.shared;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;

public interface TempInitiativeContextQueryUseCase {
    InitiativeContextDto getTempContext(Long businessId);
}
