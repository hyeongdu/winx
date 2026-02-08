package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerChangeHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerChangeUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 소유자 변경 UseCase 구현.
 * node_measure.measure_owner_id 갱신 후 node_measure_history에 이력을 적재한다.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureOwnerChangeService implements MeasureOwnerChangeUseCase {

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final MeasureOwnerChangeHistoryUseCase measureOwnerChangeHistoryUseCase;

    @Override
    public void changeMeasureOwner(Long nodeMeasureId, Long toOwnerId) {
        String updId = ContextInfoUtil.getContextUser().id();
        nodeMeasureCommandPort.updateMeasureOwnerId(nodeMeasureId, toOwnerId, updId);
        measureOwnerChangeHistoryUseCase.saveMeasureOwnerChangeToHistory(nodeMeasureId);
    }
}
