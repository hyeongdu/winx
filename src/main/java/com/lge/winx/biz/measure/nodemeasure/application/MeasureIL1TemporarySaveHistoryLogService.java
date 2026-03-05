package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTemporarySaveHistoryLogCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureIL1TemporarySaveHistoryLogUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureIL1TemporarySaveHistoryLogService implements MeasureIL1TemporarySaveHistoryLogUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final NodeMeasureHistoryQueryPort nodeMeasureHistoryQueryPort;
    private final MeasureLogCommandPort measureLogCommandPort;

    @Override
    public void recordTemporarySaveChange(MeasureTemporarySaveHistoryLogCommand command) {
        log.info("recordTemporarySaveChange request: requesterId={}, measureId={}", command.getRequesterId(),
                command.getMeasureId());

        // 1. 엔티티 조회
        NodeMeasure measure = nodeMeasureQueryPort.findById(command.getMeasureId())
                .orElseThrow(
                        () -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + command.getMeasureId()));

        // 2. History Command 조립 (isChanged 플래그는 command에서 그대로 가져옴)
        NodeMeasureHistoryChangeCommand historyCommand = NodeMeasureHistoryChangeCommandMapper
                .fromIL1TemporarySave(measure, command);

        // 3. 채번 (최대 버전 + 1)
        int version = nodeMeasureHistoryQueryPort.findMaxVersionByNodeMeasureId(measure.getId())
                .map(v -> v + 1)
                .orElse(0);
        historyCommand.setVersion(version);

        // 4. Measure History 저장
        Long historyId = nodeMeasureHistoryCommandPort.saveChangeRecord(historyCommand, command.getRequesterId());

        // 5. Measure Log 저장
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.MEASURE.getCode(),
                ComMeasureLogTypeCode.MEASURE_UPDATE_INFO.getCode(),
                historyId);
    }
}
