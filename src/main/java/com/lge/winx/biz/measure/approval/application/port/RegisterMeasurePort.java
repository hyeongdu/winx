package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateIdentificationApprovalRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.Optional;

/**
 * Measure 존재 확인 / 최초 등록(measure usecase 호출) Port.
 * 시퀀스: 1) measure 존재 유무 확인 → 2) 없으면 measure 등록 요청.
 * Adapter는 다른 개발자(measure 팀)가 measure usecase를 호출하도록 구현 예정.
 */
public interface RegisterMeasurePort {

    /**
     * measure 존재 유무 확인 (nodeInitiativeId 기준).
     * 다른 팀(measure)에서 구현 예정. 임시로 Optional.empty() 반환 가능.
     *
     * @return 존재 시 NodeMeasureDetailDto, 없으면 Optional.empty()
     */
    Optional<NodeMeasureDetailDto> findExistingMeasureByInitiativeId(Long nodeInitiativeId);

    /**
     * IL1 승인 요청용 measure 최초 등록.
     * measure usecase 호출 후 반환 DTO. 미구현 시 null 반환 가능(approval 쪽에서 기존 measure 조회로 fallback).
     *
     * @return 등록된 measure 정보(NodeMeasure), 미구현 시 null
     */
    NodeMeasure registerMeasureForIdentification(CreateIdentificationApprovalRequest request);
}
