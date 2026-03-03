package com.lge.winx.biz.measure.measureLog.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

public interface MeasureLogQueryPort {
    Page<MeasureLog> searchMeasureLogs(Long nodeMeasureId, MeasureHistorySearchRequest request, Pageable pageable);

    /**
     * 주어진 nodeMeasureId와 targetCode 목록에 해당하는 로그 중
     * regDtm이 after보다 이후인 건이 존재하는지 확인한다.
     */
    boolean existsByNodeMeasureIdAndTargetCodesAndRegDtmAfter(
            Long nodeMeasureId, List<String> targetCodes, LocalDateTime after);
}
