package com.lge.winx.biz.biznodes.persistence.port;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import java.util.Optional;

public interface TempInitiativeContextQueryPort {
    Optional<InitiativeContextDto> findTempContextByBusinessId(Long businessId);
}
