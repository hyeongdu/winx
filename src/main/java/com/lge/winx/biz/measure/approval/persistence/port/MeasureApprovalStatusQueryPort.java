package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalStatusDto;
import java.util.Optional;

/**
 * measure별 승인 요청 상태 조회 Port (Persistence).
 * nodeMeasureId + from 레벨(measure_level_code)로 해당 레벨이 from인 승인 건 중 request_count 최고 건의 상태 조회.
 */
public interface MeasureApprovalStatusQueryPort {

    /**
     * 해당 measure + from 레벨(measure_level_code)에서, from_measure_level_code가 해당 코드인 승인 건 중
     * request_count가 가장 높은 건 1건 조회. 없으면 empty.
     *
     * @param nodeMeasureId       node_measure.id
     * @param fromMeasureLevelCode measure_level_approval.from_measure_level_code (해당 measure의 현재 레벨)
     * @return 해당 레벨·최신 시도 건의 승인 상태 (없으면 empty)
     */
    Optional<MeasureApprovalStatusDto> findCurrentRequestApprovalByMeasureIdAndFromLevel(Long nodeMeasureId,
                                                                                         String fromMeasureLevelCode);
}
