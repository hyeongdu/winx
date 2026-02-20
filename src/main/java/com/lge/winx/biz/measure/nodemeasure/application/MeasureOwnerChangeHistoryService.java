package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerChangeHistoryUseCase;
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
 * measure 소유자 변경 시 node_measure_history에 이력 저장 UseCase 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureOwnerChangeHistoryService implements MeasureOwnerChangeHistoryUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final NodeMeasureHistoryChangeCommandFactory nodeMeasureHistoryChangeCommandFactory;

    @Override
    public void saveMeasureOwnerChangeToHistory(Long nodeMeasureId) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        NodeMeasureHistoryChangeCommand command = nodeMeasureHistoryChangeCommandFactory.fromWithContext(measure);
        command.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_INFO.getCode());
        command.setIsChangedMeasureOwnerId(true);
        String regId = ContextInfoUtil.getContextUser().id();
        nodeMeasureHistoryCommandPort.saveChangeRecord(command, regId);
    }
}
