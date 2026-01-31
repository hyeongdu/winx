package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureStartedDto;

/*
* 메저 Started UseCase
* */
public interface MeasureStartedUseCase {
    Long saveStarted(MeasureStartedDto request);
}
