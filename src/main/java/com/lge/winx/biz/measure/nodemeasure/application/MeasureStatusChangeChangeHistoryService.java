package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStatusChangeHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * measure 상태 변경 시 node_measure_history에 변경 이력 저장 UseCase 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureStatusChangeChangeHistoryService implements MeasureStatusChangeHistoryUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final NodeMeasureHistoryChangeCommandFactory nodeMeasureHistoryChangeCommandFactory;

    @Override
    public void saveMeasureStatusChangeToHistory(Long nodeMeasureId) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        NodeMeasureHistoryChangeCommand command = nodeMeasureHistoryChangeCommandFactory.fromWithContext(measure);
        command.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.CHANGE_STATUS.getCode());
        command.setIsChangedMeasureStatusCode(true);
        String regId = ContextInfoUtil.getContextUser().id();
        nodeMeasureHistoryCommandPort.saveChangeRecord(command, regId);
    }
}
