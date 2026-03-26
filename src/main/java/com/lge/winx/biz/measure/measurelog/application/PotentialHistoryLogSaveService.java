package com.lge.winx.biz.measure.measurelog.application;

import com.lge.winx.biz.measure.measurelog.application.port.PotentialHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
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

        String logTypeCode = ComMeasureLogTypeCode.POTENTIAL_CREATE.getCode();

        if (!isNew) {
            logTypeCode = ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode();
        }

        MeasurePotentialHistoryCreateCommand command = MeasurePotentialHistoryCreateCommand.of(
                potential, originalDetail, itemRequest, version, requesterId, now);

        MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(command);
        // TODO: remove legacy potential_change_type_code dependent flow completely.
        // history.setPotentialChangeTypeCode(changeTypeCode);

        MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

        MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = command.getDetail();
        if (detailCmd != null) {
            MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                    .toDetailHistoryEntity(savedHistory.getId(), detailCmd, requesterId, now);
            measurePotentialDetailHistoryCommandPort.save(detailHistory);
        }

        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                logTypeCode,
                savedHistory.getId(),
                version);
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
            boolean isPotentialNew,
            int version) {

        String logTypeCode = ComMeasureLogTypeCode.POTENTIAL_CREATE.getCode();

        if (!isNew) {
            logTypeCode = ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode();
        }

        MeasurePotentialHistoryCreateCommand command = MeasurePotentialHistoryCreateCommand.of(
                potential, originalDetail, newDetail, version, requesterId, now, isPotentialNew);

        MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(command);
        // TODO: remove legacy potential_change_type_code dependent flow completely.
        // history.setPotentialChangeTypeCode(changeTypeCode);

        MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

        MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = command.getDetail();
        if (detailCmd != null) {
            MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                    .toDetailHistoryEntity(savedHistory.getId(), detailCmd, requesterId, now);
            measurePotentialDetailHistoryCommandPort.save(detailHistory);
        }

        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                logTypeCode,
                savedHistory.getId(),
                version);
    }

}
