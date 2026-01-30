package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureRegistrationDto;


// 리넡으로 meausr 엔티티


/*
* 메저 등록 UseCase
* */
public interface MeasureRegistrationUseCase {
    Long saveRegistration(MeasureRegistrationDto request);
}
