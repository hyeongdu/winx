package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;

public interface NodeMeasureIl2SaveUseCase {


    /**
    *
     * IL2부터 수정 가능
     * Measure Owner 만 수정이 가능하다
     * Measure 수정 시 Measure history 남김
     * task 수정 시 task history 남김
     * potential plan 수정 시 potential plan history 남김
     *
    *
    * */
    void save(SaveNodeMeasureIl2Request request);
}