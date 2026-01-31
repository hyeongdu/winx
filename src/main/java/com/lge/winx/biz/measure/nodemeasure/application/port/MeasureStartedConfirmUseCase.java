package com.lge.winx.biz.measure.nodemeasure.application.port;

/*
 * 메저 등록 승인 확정 UseCase
 * */
public interface MeasureStartedConfirmUseCase {
    void confirmStartedApproval(Long measureId);
}
