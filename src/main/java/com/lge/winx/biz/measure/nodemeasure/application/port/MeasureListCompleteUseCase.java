package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureListCompleteRequest;

/**
 * Measure List 종료(Complete) UseCase.
 * measureIds 전체 검증(존재, status != DROP/COMPLETED) 후 건별 종료 처리.
 */
public interface MeasureListCompleteUseCase {

    void complete(MeasureListCompleteRequest request);
}
