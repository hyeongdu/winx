package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialDetailHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialHistoryItemResponse;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface PotentialExecutionHistoryUseCase {
    Page<PotentialHistoryItemResponse> getPotentialHistory(Long nodeMeasureId, Pageable pageable);
    List<PotentialDetailHistoryItemResponse> getPotentialDetailHistory(Long potentialHistoryId);
}
