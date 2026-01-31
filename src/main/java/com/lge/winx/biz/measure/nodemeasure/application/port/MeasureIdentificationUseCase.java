package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureIdentificationDto;

/*
 * 메저 Identification  UseCase
 * */
public interface MeasureIdentificationUseCase {
    Long saveIdentification(MeasureIdentificationDto request);
}
