package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelChangeHistoryUseCase;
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
 * measure 레벨 변경 시 node_measure_history에 변경 이력 저장 UseCase 구현.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureLevelChangeHistoryService implements MeasureLevelChangeHistoryUseCase {

    /** node_measure 조회 */
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    /** node_measure_history 이력 저장 */
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final NodeMeasureHistoryChangeCommandFactory nodeMeasureHistoryChangeCommandFactory;

    /**
     * measure 레벨 변경 이력을 node_measure_history에 저장한다.
     * 호출 전 node_measure.measure_level_code는 이미 변경된 상태여야 한다.
     *
     * @param nodeMeasureId    node_measure.id
     * @param measureLevelCode 변경된 measure_level_code (이력에 기록할 값)
     */
    @Override
    public void changeLevel(Long nodeMeasureId, String measureLevelCode) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        NodeMeasureHistoryChangeCommand command = nodeMeasureHistoryChangeCommandFactory.fromWithContext(measure);
        command.setMeasureLevelCode(measureLevelCode);
        command.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.CHANGE_LEVEL_STATUS.getCode());
        command.setIsChangedMeasureLevelCode(true);
        String regId = ContextInfoUtil.getContextUser().id();
        nodeMeasureHistoryCommandPort.saveChangeRecord(command, regId);
    }
}
