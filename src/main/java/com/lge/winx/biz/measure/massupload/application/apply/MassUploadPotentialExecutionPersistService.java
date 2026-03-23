package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.measureLog.application.component.PotentialHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mass Upload 전용 Potential 저장. API용 일괄 저장과 달리 <b>시트에 있는 행만</b> 신규 등록·갱신하고,
 * DB에만 있고 시트에 없는 Potential은 비활성화하지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadPotentialExecutionPersistService {

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasurePotentialDetailCommandPort measurePotentialDetailCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final PotentialHistoryRecorder potentialHistoryRecorder;

    public void savePotentialsForMassUpload(SavePotentialExecutionRequest request) {
        Long nodeMeasureId = request.getNodeMeasureId();
        String userId = ContextInfoUtil.getContextMemberNoToString();
        int potentialSize = request.getPotentials() != null ? request.getPotentials().size() : 0;
        log.info("[MassUpload] save potentials | requesterId={} nodeMeasureId={} potentialSize={}",
                userId, nodeMeasureId, potentialSize);

        LocalDateTime now = AppClock.nowDateTime();
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));

        String levelCode = measure.getMeasureLevelCode();
        if (!MeasureLevelCode.IL1.getCode().equals(levelCode) && !MeasureLevelCode.IL2.getCode().equals(levelCode)) {
            throw new CustomApiException(BaseErrorCode.MEASURE_LEVEL_INVALID,
                    "Mass Upload Potential은 IL1·IL2 Measure만 가능합니다. currentLevel=" + levelCode);
        }

        measure.setCurrencyCode(MassUploadCurrencyResolver.coalesceMeasureCurrency(request.getCurrency(), measure.getCurrencyCode()));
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
    }

    private static final Set<String> FORBIDDEN_ACCOUNT_CODES = Set.of(
            MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode(),
            MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode(),
            MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode()
    );

    private void validateMeasureAccountCodes(List<SavePotentialExecutionItemRequest> items) {
        if (items == null) {
            return;
        }
        for (SavePotentialExecutionItemRequest item : items) {
            if (FORBIDDEN_ACCOUNT_CODES.contains(item.getMeasureAccountCode())) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                        "measureAccountCode: " + item.getMeasureAccountCode());
            }
        }
    }

    private void createPotentialExecution(NodeMeasure measure, SavePotentialExecutionItemRequest item,
                                          String userId, LocalDateTime now, int historyVersion) {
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
                .filter(d -> d.getYear() != null && item.getYear() != null && d.getYear().equals(item.getYear()))
                .findFirst()
                .orElse(null);

        if (originalDetail == null) {
            // 동일 계정 Potential은 이미 있는데, 해당 연도 Detail 행만 아직 없음(예: 첫 연도 저장 후 다음 연도)
            createDetailForExistingPotential(potential, measure, item, userId, now, historyVersion);
            return;
        }

        applyPotentialUpdateAndSave(originalDetail, item, userId, now);

        log.debug("[MassUpload] potential update | potentialId={} measureId={}", potential.getId(), measure.getId());
        potentialHistoryRecorder.recordFromRequest(
                historyVersion, potential, originalDetail, item, measure, userId, now, false);
    }

    /**
     * 기존 MeasurePotential에 새 연도 Detail 행만 추가한다. Executor가 연도별로 한 번씩 호출할 때 두 번째 연도부터 이 경로로 온다.
     */
    private void createDetailForExistingPotential(
            MeasurePotential potential,
            NodeMeasure measure,
            SavePotentialExecutionItemRequest item,
            String userId,
            LocalDateTime now,
            int historyVersion) {

        MeasurePotentialDetail detail = new MeasurePotentialDetail();
        detail.setMeasurePotentialId(potential.getId());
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

        potentialHistoryRecorder.recordFromRequest(
                historyVersion, potential, null, item, measure, userId, now, false);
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
