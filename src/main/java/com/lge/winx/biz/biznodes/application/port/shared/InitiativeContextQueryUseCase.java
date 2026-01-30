package com.lge.winx.biz.biznodes.application.port.shared;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;

public interface InitiativeContextQueryUseCase {
    /**
     * InitiativeContext 조회용 UseCase.
     * Measure 생성 시 Initiative id로 InitiativeContext를 조회하여 Initiative의 node 경로 파악
     */
    InitiativeContextDto getContext(Long initiativeId);
}
