package com.lge.winx.biz.measure.measureLog.application;

import com.lge.winx.biz.measure.measureLog.application.port.PotentialHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasurePotentialHistoryCreateCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasurePotentialHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryCommandPort;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialHistoryLogSaveService implements PotentialHistoryLogSaveUseCase {

    private final MeasurePotentialHistoryCommandPort measurePotentialHistoryCommandPort;
    private final MeasurePotentialDetailHistoryCommandPort measurePotentialDetailHistoryCommandPort;
    private final MeasureLogCommandPort measureLogCommandPort;
    private final MeasurePotentialHistoryMapper measurePotentialHistoryMapper;

    @Override
    public void savePotentialHistoryAndLog(
            MeasurePotential potential,
            MeasurePotentialDetail originalDetail,
            SavePotentialExecutionItemRequest itemRequest,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isNew,
            int version) {

        String changeTypeCode = ComPotentialChangeTypeCode.INITIAL_REGISTRATION.getCode();
        String logTypeCode = ComMeasureLogTypeCode.POTENTIAL_CREATE.getCode();

        if (!isNew) {
            changeTypeCode = ComPotentialChangeTypeCode.UPDATE.getCode();
            logTypeCode = ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode();
        }

        MeasurePotentialHistoryCreateCommand command = MeasurePotentialHistoryCreateCommand.of(
                potential, originalDetail, itemRequest, version, requesterId, now);

        MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(command);
        history.setPotentialChangeTypeCode(changeTypeCode);

        MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

        MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = command.getDetail();
        if (detailCmd != null) {
            MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                    .toDetailHistoryEntity(savedHistory.getId(), version, detailCmd, requesterId, now);
            measurePotentialDetailHistoryCommandPort.save(detailHistory);
        }

        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                logTypeCode,
                savedHistory.getId());
    }

    @Override
    public void savePotentialHistoryAndLog(
            MeasurePotential potential,
            MeasurePotentialDetail originalDetail,
            MeasurePotentialDetail newDetail,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            boolean isNew,
            int version) {

        String changeTypeCode = ComPotentialChangeTypeCode.INITIAL_REGISTRATION.getCode();
        String logTypeCode = ComMeasureLogTypeCode.POTENTIAL_CREATE.getCode();

        if (!isNew) {
            changeTypeCode = ComPotentialChangeTypeCode.UPDATE.getCode();
            logTypeCode = ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode();
        }

        MeasurePotentialHistoryCreateCommand command = MeasurePotentialHistoryCreateCommand.of(
                potential, originalDetail, newDetail, version, requesterId, now);

        MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(command);
        history.setPotentialChangeTypeCode(changeTypeCode);

        MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

        MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = command.getDetail();
        if (detailCmd != null) {
            MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                    .toDetailHistoryEntity(savedHistory.getId(), version, detailCmd, requesterId, now);
            measurePotentialDetailHistoryCommandPort.save(detailHistory);
        }

        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                logTypeCode,
                savedHistory.getId());
    }

    @Override
    public void savePotentialDeletionHistoryAndLog(
            MeasurePotential potential,
            java.util.List<MeasurePotentialDetail> lastDetails,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now,
            int version) {

        MeasurePotentialHistoryCreateCommand command = MeasurePotentialHistoryCreateCommand.of(
                potential, (MeasurePotentialDetail) null, (MeasurePotentialDetail) null, version, requesterId, now);

        MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(command);
        history.setPotentialChangeTypeCode(ComPotentialChangeTypeCode.UPDATE.getCode());

        MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

        if (lastDetails != null) {
            for (MeasurePotentialDetail detail : lastDetails) {
                MeasurePotentialHistoryCreateCommand detailCommand = MeasurePotentialHistoryCreateCommand.of(
                        potential, detail, detail, version, requesterId, now);
                MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = detailCommand.getDetail();
                if (detailCmd != null) {
                    MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                            .toDetailHistoryEntity(savedHistory.getId(), version, detailCmd, requesterId, now);
                    measurePotentialDetailHistoryCommandPort.save(detailHistory);
                }
            }
        }

        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                ComMeasureLogTypeCode.POTENTIAL_DELETE.getCode(),
                savedHistory.getId());
    }
}
