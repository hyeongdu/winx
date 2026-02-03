package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.TempInitiativeContextQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TempInitiativeContextQueryService implements TempInitiativeContextQueryUseCase {

    private final TempInitiativeContextQueryPort tempInitiativeContextQueryPort;

    @Override
    public InitiativeContextDto getTempContext(Long businessId) {
        return tempInitiativeContextQueryPort.findTempContextByBusinessId(businessId)
                .orElseThrow(() -> new CustomApiException(
                        BaseErrorCode.NODE_INITIATIVE_NOT_FOUND,
                        "Temp context not found. businessId=" + businessId));
    }
}
