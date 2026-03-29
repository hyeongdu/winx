package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialDetailHistoryResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialHistoryItemResponse;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PotentialExecutionHistoryUseCase {
    Page<PotentialHistoryItemResponse> getPotentialHistory(Long nodeMeasureId, Pageable pageable);
    List<PotentialDetailHistoryResponse> getPotentialDetailHistory(Long potentialId);

    /**
     * 노드 측정 + 이력 버전 단위로, 해당 버전에 캡처된 모든 Potential 헤더·상세 이력을 반환한다.
     */
    List<PotentialDetailHistoryResponse> getPotentialHistoryDetailByNodeMeasureAndVersion(Long nodeMeasureId, int version);
}
