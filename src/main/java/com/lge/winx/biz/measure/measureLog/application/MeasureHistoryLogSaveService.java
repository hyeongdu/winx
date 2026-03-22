package com.lge.winx.biz.measure.measureLog.application;

import com.lge.winx.biz.measure.measureLog.application.port.MeasureHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryQueryPort;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureHistoryLogSaveService implements MeasureHistoryLogSaveUseCase {

    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final NodeMeasureHistoryQueryPort nodeMeasureHistoryQueryPort;
    private final MeasureLogCommandPort measureLogCommandPort;

    @Override
    public void saveMeasureHistory(NodeMeasure measure, SaveNodeMeasureIl2Request request, String requesterId) {
        if (measure == null || request == null) {
            log.warn("saveMeasureHistory invalid parameters: requesterId={}", requesterId);
            return;
        }

        // 1. History Command 조립
        NodeMeasureHistoryChangeCommand historyCommand = NodeMeasureHistoryChangeCommandMapper.fromIl2Save(measure,
                request);

        // 2. 채번 (최대 버전 + 1)
        int version = nodeMeasureHistoryQueryPort.findMaxVersionByNodeMeasureId(measure.getId())
                .map(v -> v + 1)
                .orElse(0);
        historyCommand.setVersion(version);

        // 3. Measure History 저장
        Long historyId = nodeMeasureHistoryCommandPort.saveChangeRecord(historyCommand, requesterId);

        // 4. Measure Log 저장
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.MEASURE.getCode(),
                ComMeasureLogTypeCode.MEASURE_UPDATE_INFO.getCode(),
                historyId);
    }

    @Override
    public void saveMeasureHistory(NodeMeasure measure, String currency, String requesterId) {
        if (measure == null || currency == null) {
            log.warn("saveMeasureHistory(currency) invalid parameters: requesterId={}", requesterId);
            return;
        }

        // 1. History Command 조립 (currency 변경 이력)
        NodeMeasureHistoryChangeCommand historyCommand =
                NodeMeasureHistoryChangeCommandMapper.fromPotentialExecutionSave(measure, currency);

        // 2. 채번 (최대 버전 + 1)
        int version = nodeMeasureHistoryQueryPort.findMaxVersionByNodeMeasureId(measure.getId())
                .map(v -> v + 1)
                .orElse(0);
        historyCommand.setVersion(version);

        // 3. Measure History 저장
        Long historyId = nodeMeasureHistoryCommandPort.saveChangeRecord(historyCommand, requesterId);

        // 4. Measure Log 저장
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.MEASURE.getCode(),
                ComMeasureLogTypeCode.MEASURE_UPDATE_INFO.getCode(),
                historyId);
    }

    @Override
    public void saveMeasureHistoryIfFirstIl2MassUploadBaseline(NodeMeasure measure, String requesterId) {
        if (measure == null || measure.getId() == null) {
            log.warn("saveMeasureHistoryIfFirstIl2MassUploadBaseline invalid measure: requesterId={}", requesterId);
            return;
        }
        if (!MeasureLevelCode.IL2.getCode().equals(measure.getMeasureLevelCode())) {
            return;
        }
        boolean alreadyHasIl2UpdateInfo = nodeMeasureHistoryQueryPort
                .existsByNodeMeasureIdAndMeasureLevelCodeAndMeasureChangeTypeCode(
                        measure.getId(),
                        MeasureLevelCode.IL2.getCode(),
                        ComMeasureChangeTypeCode.UPDATE_INFO.getCode());
        if (alreadyHasIl2UpdateInfo) {
            return;
        }

        NodeMeasureHistoryChangeCommand historyCommand =
                NodeMeasureHistoryChangeCommandMapper.fromIl2MassUploadBaseline(measure);
        int version = nodeMeasureHistoryQueryPort.findMaxVersionByNodeMeasureId(measure.getId())
                .map(v -> v + 1)
                .orElse(0);
        historyCommand.setVersion(version);

        Long historyId = nodeMeasureHistoryCommandPort.saveChangeRecord(historyCommand, requesterId);
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.MEASURE.getCode(),
                ComMeasureLogTypeCode.MEASURE_UPDATE_INFO.getCode(),
                historyId);
    }

    @Override
    public void saveSubmissionLog(NodeMeasure measure, Long submissionId, String requesterId) {
        if (measure == null || submissionId == null) {
            log.warn("saveSubmissionLog invalid parameters: requesterId={}", requesterId);
            return;
        }

        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.SUBMISSION.getCode(),
                ComMeasureLogTypeCode.SUBMISSION_COMPLETED.getCode(),
                submissionId);
    }
}
