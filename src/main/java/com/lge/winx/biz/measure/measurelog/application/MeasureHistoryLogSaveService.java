package com.lge.winx.biz.measure.measurelog.application;

import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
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

    private final MeasureUnifiedLogUseCase measureUnifiedLogUseCase;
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

        if (isVersionManagedUpdate(historyCommand)) {
            measureUnifiedLogUseCase.updateMeasureInfoLogWithVersion(measure.getId(), historyCommand, requesterId);
        } else {
            measureUnifiedLogUseCase.updateMeasureInfoLogWithoutVersion(measure.getId(), historyCommand, requesterId);
        }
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

        if (isVersionManagedUpdate(historyCommand)) {
            measureUnifiedLogUseCase.updateMeasureInfoLogWithVersion(measure.getId(), historyCommand, requesterId);
        } else {
            measureUnifiedLogUseCase.updateMeasureInfoLogWithoutVersion(measure.getId(), historyCommand, requesterId);
        }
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
        measureUnifiedLogUseCase.updateMeasureInfoLogWithoutVersion(measure.getId(), historyCommand, requesterId);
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
                submissionId,
                null);
    }

    private static boolean isVersionManagedUpdate(NodeMeasureHistoryChangeCommand historyCommand) {
        return Boolean.TRUE.equals(historyCommand.getIsChangedDescription())
                || Boolean.TRUE.equals(historyCommand.getIsChangedMeasureFrequencyCode())
                || Boolean.TRUE.equals(historyCommand.getIsChangedMeasureCustomizedCode())
                || Boolean.TRUE.equals(historyCommand.getIsChangedAssumptionOfMeasure());
    }
}
