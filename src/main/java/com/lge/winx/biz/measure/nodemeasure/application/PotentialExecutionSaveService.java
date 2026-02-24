package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasurePotentialHistoryCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasurePotentialHistoryMapper;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialExecutionSaveService implements PotentialExecutionSaveUseCase {

        private final MeasurePotentialQueryPort measurePotentialQueryPort;
        private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
        private final MeasurePotentialDetailCommandPort measurePotentialDetailCommandPort;
        private final MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;
        private final MeasurePotentialHistoryCommandPort measurePotentialHistoryCommandPort;
        private final MeasurePotentialDetailHistoryCommandPort measurePotentialDetailHistoryCommandPort;
        private final MeasurePotentialHistoryMapper measurePotentialHistoryMapper;
        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final MeasureLogCommandPort measureLogCommandPort;

        @Override
        public void savePotentials(SavePotentialExecutionRequest request) {
                Long nodeMeasureId = request.getNodeMeasureId();
                String userId = ContextInfoUtil.getContextMemberNoToString();

                int potentialSize = request.getPotentials() != null ? request.getPotentials().size() : 0;
                log.info("saveExecutionPotentials request: requesterId={}, nodeMeasureId={}, potentialSize={}", userId,
                                nodeMeasureId, potentialSize);

                LocalDateTime now = AppClock.nowDateTime();

                NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND,
                                                "id: " + nodeMeasureId));

                if (!MeasureLevelCode.IL2.getCode().equals(measure.getMeasureLevelCode())) {
                        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
                }

                Map<Long, MeasurePotential> potentialMap = measurePotentialQueryPort
                                .findActiveByNodeMeasureId(nodeMeasureId)
                                .stream()
                                .collect(Collectors.toMap(MeasurePotential::getId, p -> p));

                for (SavePotentialExecutionItemRequest item : request.getPotentials()) {
                        if (item.getId() == null) {
                                createPotentialExecution(measure, item, userId, now);
                        } else {
                                MeasurePotential potential = getValidPotential(potentialMap, item.getId());
                                processPotentialExecution(potential, measure, item, userId, now);
                        }
                }
        }

        private void createPotentialExecution(NodeMeasure measure, SavePotentialExecutionItemRequest item,
                        String userId,
                        LocalDateTime now) {
                // 1. MeasurePotential 신규 생성
                MeasurePotential potential = new MeasurePotential();
                potential.setNodeMeasureId(measure.getId());
                potential.setMeasureAccountCode(item.getMeasureAccountCode());
                potential.setMeasureAccountName(item.getMeasureAccountName());
                potential.setIsActive(true);
                potential.setTrackingId(1);
                potential.setRegId(userId);
                potential.setRegDtm(now);
                potential.setUpdId(userId);
                potential.setUpdDtm(now);

                measurePotentialQueryPort.findMaxTrackingIdByNodeMeasureId(measure.getId()).ifPresent(maxTrackingId -> {
                        potential.setTrackingId(Math.max(potential.getTrackingId(), maxTrackingId) + 1);
                });

                MeasurePotential savedPotential = measurePotentialQueryPort.save(potential);

                // 2. MeasurePotentialDetail 신규 생성
                MeasurePotentialDetail detail = new MeasurePotentialDetail();
                detail.setMeasurePotentialId(savedPotential.getId());
                detail.setYear(item.getYear());
                detail.setAmountJan(item.getAmountJan());
                detail.setAmountFeb(item.getAmountFeb());
                detail.setAmountMar(item.getAmountMar());
                detail.setAmountApr(item.getAmountApr());
                detail.setAmountMay(item.getAmountMay());
                detail.setAmountJun(item.getAmountJun());
                detail.setAmountJul(item.getAmountJul());
                detail.setAmountAug(item.getAmountAug());
                detail.setAmountSep(item.getAmountSep());
                detail.setAmountOct(item.getAmountOct());
                detail.setAmountNov(item.getAmountNov());
                detail.setAmountDec(item.getAmountDec());
                detail.setTotalAmount(item.getTotalAmount());
                detail.setRegId(userId);
                detail.setRegDtm(now);
                detail.setUpdId(userId);
                detail.setUpdDtm(now);

                MeasurePotentialDetail savedDetail = measurePotentialDetailCommandPort.save(detail);
                item.setDetailId(savedDetail.getId());

                // 3. Command 생성 및 History 저장
                // 신규 생성이므로 원본에 null을 넘겨 isChanged=true를 유도
                MeasurePotentialHistoryCreateCommand command = MeasurePotentialHistoryCreateCommand.of(
                                savedPotential, null, item, 1, userId, now);

                MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(command);
                history.setPotentialChangeTypeCode(ComPotentialChangeTypeCode.INITIAL_REGISTRATION.getCode());
                MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

                MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = command.getDetail();
                if (detailCmd != null) {
                        MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                                        .toDetailHistoryEntity(savedHistory.getId(), 1, detailCmd, userId, now);
                        measurePotentialDetailHistoryCommandPort.save(detailHistory);
                }

                measureLogCommandPort.save(
                                measure.getId(),
                                measure.getMeasureLevelCode(),
                                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                                ComMeasureLogTypeCode.POTENTIAL_CREATE.getCode(),
                                savedHistory.getId());
        }

        private void processPotentialExecution(
                        MeasurePotential potential,
                        NodeMeasure measure,
                        SavePotentialExecutionItemRequest item,
                        String userId,
                        LocalDateTime now) {

                List<MeasurePotentialDetail> originalDetails = measurePotentialDetailQueryPort
                                .findByMeasurePotentialId(potential.getId());

                MeasurePotentialDetail originalDetail = originalDetails.stream()
                                .filter(d -> d.getId().equals(item.getDetailId()))
                                .findFirst()
                                .orElse(null);

                int version = measurePotentialHistoryQueryPort
                                .findMaxVersionByMeasurePotentialId(potential.getId())
                                .map(v -> v + 1)
                                .orElse(1);

                MeasurePotentialHistoryCreateCommand command = MeasurePotentialHistoryCreateCommand.of(
                                potential, originalDetail, item, version, userId, now);

                applyPotentialUpdateAndSave(originalDetail, item, userId, now);

                MeasurePotentialHistory history = measurePotentialHistoryMapper.toHistoryEntity(command);
                history.setPotentialChangeTypeCode(ComPotentialChangeTypeCode.UPDATE.getCode());
                MeasurePotentialHistory savedHistory = measurePotentialHistoryCommandPort.save(history);

                MeasurePotentialHistoryCreateCommand.DetailCommand detailCmd = command.getDetail();
                if (detailCmd != null) {
                        MeasurePotentialDetailHistory detailHistory = measurePotentialHistoryMapper
                                        .toDetailHistoryEntity(savedHistory.getId(), version, detailCmd, userId, now);
                        measurePotentialDetailHistoryCommandPort.save(detailHistory);
                }

                measureLogCommandPort.save(
                                measure.getId(),
                                measure.getMeasureLevelCode(),
                                ComMeasureLogTargetCode.POTENTIAL.getCode(),
                                ComMeasureLogTypeCode.POTENTIAL_UPDATE.getCode(),
                                savedHistory.getId());
        }

        private MeasurePotential getValidPotential(Map<Long, MeasurePotential> map, Long id) {
                MeasurePotential potential = map.get(id);
                if (potential == null) {
                        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
                }
                return potential;
        }

        private void applyPotentialUpdateAndSave(
                        MeasurePotentialDetail orig,
                        SavePotentialExecutionItemRequest req,
                        String userId,
                        LocalDateTime now) {

                if (orig != null && req != null) {
                        orig.setAmountJan(req.getAmountJan());
                        orig.setAmountFeb(req.getAmountFeb());
                        orig.setAmountMar(req.getAmountMar());
                        orig.setAmountApr(req.getAmountApr());
                        orig.setAmountMay(req.getAmountMay());
                        orig.setAmountJun(req.getAmountJun());
                        orig.setAmountJul(req.getAmountJul());
                        orig.setAmountAug(req.getAmountAug());
                        orig.setAmountSep(req.getAmountSep());
                        orig.setAmountOct(req.getAmountOct());
                        orig.setAmountNov(req.getAmountNov());
                        orig.setAmountDec(req.getAmountDec());
                        orig.setTotalAmount(req.getTotalAmount());
                        orig.setUpdId(userId);
                        orig.setUpdDtm(now);
                        measurePotentialDetailCommandPort.save(orig);
                }
        }
}
