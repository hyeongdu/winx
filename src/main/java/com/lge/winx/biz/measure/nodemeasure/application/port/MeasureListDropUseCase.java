package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureListDropRequest;

/**
 * Measure List Drop UseCase.
 * measureIds 전체 검증(존재, status != DROP/COMPLETED) 후 건별 Drop 처리.
 */
public interface MeasureListDropUseCase {

    void drop(MeasureListDropRequest request);
}
