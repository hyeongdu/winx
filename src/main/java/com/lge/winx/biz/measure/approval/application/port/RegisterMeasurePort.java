package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL1Request;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;

/**
 * Measure 최초 등록(measure usecase 호출) Port.
 * IL1 플로우 2단계: measure usecase 호출 후 반환값 수신.
 * Adapter는 다른 개발자(measure 팀)가 measure usecase를 호출하도록 구현 예정.
 */
public interface RegisterMeasurePort {

    /**
     * IL1 승인 요청용 measure 최초 등록.
     * measure usecase 호출 후 반환 DTO. 미구현 시 null 반환 가능(approval 쪽에서 기존 measure 조회로 fallback).
     *
     * @return 등록된 measure 정보(NodeMeasureDto), 미구현 시 null
     */
    NodeMeasureDto registerMeasureForIL1(CreateMeasureLevelUpIL1Request request);
}
