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
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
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

    private final MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;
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
            boolean isNew) {

        int version = 1;
        String changeTypeCode = ComPotentialChangeTypeCode.INITIAL_REGISTRATION.getCode();
        String logTypeCode = ComMeasureLogTypeCode.POTENTIAL_CREATE.getCode();

        if (!isNew) {
            version = measurePotentialHistoryQueryPort
                    .findMaxVersionByMeasurePotentialId(potential.getId())
                    .map(v -> v + 1)
                    .orElse(0);
            changeTypeCode = ComPotentialChangeTypeCode.UPDATE.getCode();
            logTypeCode = ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode();
        }

        // 1. History 엔티티 생성을 위한 Command 조립
        MeasurePotentialHistoryCreateCommand command = MeasurePotentialHistoryCreateCommand.of(
                potential, originalDetail, itemRequest, version, requesterId, now);

        MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(command);
        history.setPotentialChangeTypeCode(changeTypeCode);

        // 2. 부모 History DB 저장
        MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

        // 3. 자식 Detail History DB 저장 (월별 금액 내역)
        MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = command.getDetail();
        if (detailCmd != null) {
            MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                    .toDetailHistoryEntity(savedHistory.getId(), version, detailCmd, requesterId, now);
            measurePotentialDetailHistoryCommandPort.save(detailHistory);
        }

        // 4. MeasureLog 저장 (TargetCode=POTENTIAL 등)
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
            boolean isNew) {

        int version = 1;
        String changeTypeCode = ComPotentialChangeTypeCode.INITIAL_REGISTRATION.getCode();
        String logTypeCode = ComMeasureLogTypeCode.POTENTIAL_CREATE.getCode();

        if (!isNew) {
            version = measurePotentialHistoryQueryPort
                    .findMaxVersionByMeasurePotentialId(potential.getId())
                    .map(v -> v + 1)
                    .orElse(0);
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
}
