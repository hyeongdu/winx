package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import java.util.Optional;

public interface InitiativeContextQueryPort {
    Optional<InitiativeContextDto> findContextByInitiativeId(Long initiativeId);
}
