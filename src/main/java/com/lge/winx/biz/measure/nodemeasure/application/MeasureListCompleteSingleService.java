package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.alarm.application.dto.MeasureEndStatusChangeAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.MeasureEndStatusChangeAlarmNotifyUseCase;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureListCompleteSingleUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureStatusPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.syslog.application.port.MeasureListCompleteSystemLogUseCase;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 1건 종료(Complete) 처리.
 * node_measure 상태 변경 후 measure_history, measure_log, system_log 기록.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureListCompleteSingleService implements MeasureListCompleteSingleUseCase {

    private final MeasureStatusPort measureStatusPort;
    private final NodeMeasureHistoryChangeCommandFactory nodeMeasureHistoryChangeCommandFactory;
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final MeasureLogCommandPort measureLogCommandPort;
    private final MeasureListCompleteSystemLogUseCase measureListCompleteSystemLogUseCase;
    private final MeasureEndStatusChangeAlarmNotifyUseCase measureEndStatusChangeAlarmNotifyUseCase;

    @Override
    public void process(NodeMeasure measure) {
        String regId = ContextInfoUtil.getContextMemberNoToString();
        log.info("[MeasureListCompleteSingle] process measureId={}, trackingId={}, name={}, regId={}",
                measure.getId(), measure.getTrackingId(), measure.getName(), regId);

        // 1. measure 상태 변경
        measureStatusPort.updateMeasureStatusCode(measure.getId(), ComMeasureStatusCode.COMPLETED.getCode());

        // 1-1. Measure 종료 알림 적재 (상태 변경 후)
        measureEndStatusChangeAlarmNotifyUseCase.notify(
                MeasureEndStatusChangeAlarmNotifyCommand.builder()
                        .nodeBusinessId(measure.getNodeBusinessId())
                        .nodeMeasureId(measure.getId())
                        .measureTrackingId(measure.getTrackingId())
                        .measureName(measure.getName())
                        // Controller 수신자: module controller
                        .controllerId(measure.getModuleControllerId() == null ? null : String.valueOf(measure.getModuleControllerId()))
                        .measureOwnerId(measure.getMeasureOwnerId() == null ? null : String.valueOf(measure.getMeasureOwnerId()))
                        .build());

        // 2. measure_history (CHANGE_STATUS)
        NodeMeasureHistoryChangeCommand historyCommand = nodeMeasureHistoryChangeCommandFactory.fromWithContext(measure);
        historyCommand.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.CHANGE_STATUS.getCode());
        historyCommand.setIsChangedMeasureStatusCode(true);
        historyCommand.setMeasureStatusCode(ComMeasureStatusCode.COMPLETED.getCode());
        Long historyId = nodeMeasureHistoryCommandPort.saveChangeRecord(historyCommand, regId);

        // 3. measure_log
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.MEASURE.getCode(),
                ComMeasureLogTypeCode.MEASURE_CHANGE_STATUS.getCode(),
                historyId,
                historyCommand.getVersion());

        // 4. system_log (Measure List 07)
        measureListCompleteSystemLogUseCase.save(measure.getId(), measure.getNodeBusinessId());
        log.debug("[MeasureListCompleteSingle] done measureId={}, historyId={}", measure.getId(), historyId);
    }
}
