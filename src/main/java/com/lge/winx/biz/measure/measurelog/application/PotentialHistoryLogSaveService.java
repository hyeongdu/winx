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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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
                potential, originalDetail, itemRequest, version, requesterId, now, measure.getCurrencyCode());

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
                potential, originalDetail, newDetail, version, requesterId, now, isPotentialNew, measure.getCurrencyCode());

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
    public void savePotentialHistoryAndLogForPotential(
            MeasurePotential potentialBaseline,
            Map<Long, MeasurePotentialDetail> oldDetailsById,
            List<MeasurePotentialDetail> newDetails,
            boolean isPotentialNew,
            int version,
            NodeMeasure measure,
            String requesterId,
            LocalDateTime now) {

        if (newDetails == null || newDetails.isEmpty()) {
            return;
        }

        Map<Long, MeasurePotentialDetail> oldMap = oldDetailsById != null ? oldDetailsById : Map.of();
        List<MeasurePotentialHistoryCreateCommand> perDetail = new ArrayList<>();
        boolean anyNewDetailRow = false;
        boolean anyExistingDetailRow = false;

        for (MeasurePotentialDetail newDetail : newDetails) {
            MeasurePotentialDetail oldDetail = oldMap.get(newDetail.getId());
            MeasurePotentialDetail detailBaseline = (version == 0) ? newDetail : oldDetail;
            boolean isNewDetailRow = (version != 0) && (oldDetail == null);
            if (isNewDetailRow) {
                anyNewDetailRow = true;
            } else {
                anyExistingDetailRow = true;
            }

            MeasurePotentialHistoryCreateCommand cmd = MeasurePotentialHistoryCreateCommand.of(
                    potentialBaseline,
                    detailBaseline,
                    newDetail,
                    version,
                    requesterId,
                    now,
                    isPotentialNew,
                    measure.getCurrencyCode());
            perDetail.add(cmd);
        }

        MeasurePotentialHistoryCreateCommand headerCmd = MeasurePotentialHistoryCreateCommand.mergeHeaderOnly(perDetail);
        MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(headerCmd);
        MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

        for (MeasurePotentialHistoryCreateCommand c : perDetail) {
            MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = c.getDetail();
            if (detailCmd != null) {
                MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                        .toDetailHistoryEntity(savedHistory.getId(), detailCmd, requesterId, now);
                measurePotentialDetailHistoryCommandPort.save(detailHistory);
            }
        }

        String logTypeCode = (anyNewDetailRow && !anyExistingDetailRow)
                ? ComMeasureLogTypeCode.POTENTIAL_CREATE.getCode()
                : ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode();
        measureLogCommandPort.save(
                measure.getId(),
                measure.getMeasureLevelCode(),
                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                logTypeCode,
                savedHistory.getId(),
                version);
    }

}
