package com.lge.winx.biz.measure.approval.application.adapter;

import com.lge.winx.biz.measure.approval.api.dto.CreateIdentificationApprovalRequest;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.application.port.RegisterMeasurePort;
import java.util.Optional;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Measure 존재 확인 / 최초 등록 Port 스텁 구현.
 * measure usecase는 다른 개발자(measure 팀)가 구현 예정.
 * - findExistingMeasureByInitiativeId: 임시 Optional.empty() (다른 팀 구현 예정)
 * - registerMeasureForIdentification: 임시 null 반환 (approval 서비스에서 기존 measure 조회로 fallback)
 */
@Component
@Primary
public class RegisterMeasureAdapter implements RegisterMeasurePort {

    @Override
    public Optional<NodeMeasureDto> findExistingMeasureByInitiativeId(Long nodeInitiativeId) {
        return Optional.empty(); // measure 존재 확인 — 다른 팀 구현 예정
    }

    @Override
    public NodeMeasureDto registerMeasureForIdentification(CreateIdentificationApprovalRequest request) {
        return null; // measure 등록 — 다른 개발자 구현 예정
    }
}
