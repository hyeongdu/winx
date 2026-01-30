package com.lge.winx.biz.measure.approval.application.adapter;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureLevelUpIL1Request;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.application.port.RegisterMeasurePort;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Measure 최초 등록 Port 스텁 구현.
 * measure usecase는 다른 개발자가 구현 예정이므로, 현재는 null 반환(approval 서비스에서 기존 measure 조회로 fallback).
 * measure 팀에서 measure usecase 연동 시 이 Adapter를 실제 measure usecase 호출로 교체하면 됨.
 */
@Component
@Primary
public class RegisterMeasureAdapter implements RegisterMeasurePort {

    @Override
    public NodeMeasureDto registerMeasureForIL1(CreateMeasureLevelUpIL1Request request) {
        return null; // measure usecase 미구현 — 다른 개발자 구현 예정
    }
}
