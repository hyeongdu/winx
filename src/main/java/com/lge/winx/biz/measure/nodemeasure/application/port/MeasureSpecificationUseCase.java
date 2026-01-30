package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSpecificationDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;


//승인되면 3단계
// 3-4단계에서는 유스케이스 필요없음


/*
 * 메저 구체화 UseCase
 * */
public interface MeasureSpecificationUseCase {
    NodeMeasure saveSpecification(MeasureSpecificationDto request);
}
