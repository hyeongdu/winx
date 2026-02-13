package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureLevelItemResponse;
import java.util.List;

/**
 * measure_level 테이블 조회 UseCase.
 * code, levelup_action_name, gate_level_name 목록 반환.
 */
public interface MeasureLevelQueryUseCase {

    /**
     * 사용 중(is_active=true)인 measure_level 목록을 code 오름차순으로 반환.
     *
     * @return code, levelupActionName, gateLevelName 목록
     */
    List<MeasureLevelItemResponse> getMeasureLevelList();
}
