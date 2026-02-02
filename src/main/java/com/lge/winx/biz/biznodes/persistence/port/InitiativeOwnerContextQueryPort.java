package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import java.util.Optional;

public interface InitiativeOwnerContextQueryPort {
    Optional<InitiativeOwnerContextDto> findOwnerContextByInitiativeId(Long initiativeId);
}