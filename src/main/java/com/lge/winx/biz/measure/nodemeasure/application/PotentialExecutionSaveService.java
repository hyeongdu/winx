package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionSaveUseCase;
import com.lge.winx.biz.measure.measureLog.application.component.PotentialHistoryRecorder;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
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
        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final PotentialHistoryRecorder potentialHistoryRecorder;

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

                MeasureLevelCode levelCode = MeasureLevelCode.fromCode(measure.getMeasureLevelCode());
                if (levelCode.getCode().compareTo(MeasureLevelCode.IL2.getCode()) < 0) {
                        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
                }

                // currency는 dirty checking으로 저장 (변경된 경우에만 UPDATE 발생)
                // dirty checking은 Transaction 이 끝날 때 변경 내용이 있는 경우 자동으로 업데이트를 해줌
                measure.setCurrencyCode(request.getCurrency());

                validateMeasureAccountCodes(request.getPotentials());

                Map<Long, MeasurePotential> potentialMap = measurePotentialQueryPort
                                .findActiveByNodeMeasureId(nodeMeasureId)
                                .stream()
                                .collect(Collectors.toMap(MeasurePotential::getId, p -> p));

                int historyVersion = potentialHistoryRecorder.openVersion(nodeMeasureId);

                for (SavePotentialExecutionItemRequest item : request.getPotentials()) {
                        if (item.getId() == null) {
                                createPotentialExecution(measure, item, userId, now, historyVersion);
                        } else {
                                MeasurePotential potential = getValidPotential(potentialMap, item.getId());
                                processPotentialExecution(potential, measure, item, userId, now, historyVersion);
                        }
                }

                // 요청에 포함되지 않은 기존 활성 Potential은 soft-delete (isActive = false)
                Set<Long> requestPotentialIds = request.getPotentials().stream()
                                .map(SavePotentialExecutionItemRequest::getId)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toSet());

                // 삭제 처리
                deactivateMissingPotentials(potentialMap, requestPotentialIds, measure, userId, now, historyVersion);
        }

        /** 요청에 없는 기존 활성 Potential을 soft-delete하고 삭제 이력을 기록한다. */
        private void deactivateMissingPotentials(
                        Map<Long, MeasurePotential> potentialMap,
                        Set<Long> requestPotentialIds,
                        NodeMeasure measure,
                        String userId,
                        LocalDateTime now,
                        int historyVersion) {

                List<MeasurePotential> deleteTargets = potentialMap.values().stream()
                                .filter(p -> !requestPotentialIds.contains(p.getId()))
                                .toList();

                if (deleteTargets.isEmpty()) {
                        return;
                }

                // detail 배치 조회 (N+1 방지) - potential : detail = 1:N
                List<Long> deleteTargetIds = deleteTargets.stream().map(MeasurePotential::getId).toList();
                Map<Long, List<MeasurePotentialDetail>> detailsByPotentialId =
                                measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(deleteTargetIds)
                                                .stream()
                                                .collect(Collectors.groupingBy(
                                                                MeasurePotentialDetail::getMeasurePotentialId));

                for (MeasurePotential potential : deleteTargets) {
                        potential.setIsActive(false);
                        potential.setUpdId(userId);
                        potential.setUpdDtm(now);
                        measurePotentialQueryPort.save(potential);

                        List<MeasurePotentialDetail> lastDetails =
                                        detailsByPotentialId.getOrDefault(potential.getId(), List.of());
                        potentialHistoryRecorder.recordDeletion(
                                        historyVersion,
                                        potential, lastDetails, measure, userId, now);
                }
        }

        private static final Set<String> FORBIDDEN_ACCOUNT_CODES = Set.of(
                MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode(),
                MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode(),
                MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode()
        );

        private void validateMeasureAccountCodes(List<SavePotentialExecutionItemRequest> items) {
                if (items == null) return;
                for (SavePotentialExecutionItemRequest item : items) {
                        if (FORBIDDEN_ACCOUNT_CODES.contains(item.getMeasureAccountCode())) {
                                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                                                "measureAccountCode: " + item.getMeasureAccountCode());
                        }
                }
        }

        private void createPotentialExecution(NodeMeasure measure, SavePotentialExecutionItemRequest item,
                        String userId,
                        LocalDateTime now,
                        int historyVersion) {
                // 1. MeasurePotential 신규 생성
                MeasurePotential potential = new MeasurePotential();
                potential.setNodeMeasureId(measure.getId());
                potential.setMeasureAccountCode(item.getMeasureAccountCode());
                potential.setMeasureAccountName(item.getMeasureAccountName());
                potential.setIsActive(true);
                potential.setTrackingId(1); //TODO: 확인필요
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

                // 3. History 및 MeasureLog 저장 (신규)
                potentialHistoryRecorder.recordFromRequest(
                                historyVersion, savedPotential, null, item, measure, userId, now, true);
        }

        private void processPotentialExecution(
                        MeasurePotential potential,
                        NodeMeasure measure,
                        SavePotentialExecutionItemRequest item,
                        String userId,
                        LocalDateTime now,
                        int historyVersion) {

                List<MeasurePotentialDetail> originalDetails = measurePotentialDetailQueryPort
                                .findByMeasurePotentialId(potential.getId());

                MeasurePotentialDetail originalDetail = originalDetails.stream()
                                .filter(d -> d.getId().equals(item.getDetailId()))
                                .findFirst()
                                .orElse(null);

                applyPotentialUpdateAndSave(originalDetail, item, userId, now);

                log.info("potential:{}, originalDetail:{}, item:{}, measure:{}, userId:{}, now:{}, false:{}",
                         potential, originalDetail, item, measure, userId, now, false);
                // History 및 MeasureLog 적재 역할 이관
                potentialHistoryRecorder.recordFromRequest(
                                historyVersion, potential, originalDetail, item, measure, userId, now, false);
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
