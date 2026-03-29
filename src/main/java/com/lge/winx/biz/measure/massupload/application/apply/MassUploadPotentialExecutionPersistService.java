package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasurePotentialHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialUpdateSnapshotResult;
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

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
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
    private final NodeMeasurePotentialHistoryRecorder potentialHistoryRecorder;

    /**
     * Mass Upload IL2 Implementation 전용 — 한 Measure의 모든 계정·연도 items를 한 번에 저장하고
     * 히스토리를 <b>1건</b>만 기록한다.
     * <p>동일 배치 안에서 신규 계정(id=null)이 여러 연도로 들어오면, 첫 번째 연도에 Potential을 생성한 뒤
     * 같은 계정 키의 후속 연도는 Detail만 추가한다.</p>
     */
    public void saveAllPotentialsForMassUpload(Long nodeMeasureId, List<SavePotentialExecutionItemRequest> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        String userId = ContextInfoUtil.getContextMemberNoToString();
        LocalDateTime now = AppClock.nowDateTime();

        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));

        String levelCode = measure.getMeasureLevelCode();
        if (!MeasureLevelCode.IL1.getCode().equals(levelCode) && !MeasureLevelCode.IL2.getCode().equals(levelCode)) {
            throw new CustomApiException(BaseErrorCode.MEASURE_LEVEL_INVALID,
                    "Mass Upload Potential은 IL1·IL2 Measure만 가능합니다. currentLevel=" + levelCode);
        }

        validateMeasureAccountCodes(items);

        // before 스냅샷 (1회)
        List<MeasurePotential> activeBefore = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        Map<Long, MeasurePotential> oldPotentialById = toPotentialMap(activeBefore);
        Map<Long, List<MeasurePotentialDetail>> oldDetailsByPotentialId = snapshotDetails(activeBefore);

        // 기존 계정 → Potential 맵 (배치 내 신규 생성분도 즉시 추가하여 같은 계정의 2번째 연도부터 Detail로 처리)
        Map<String, MeasurePotential> potentialByAccountKey = new LinkedHashMap<>();
        for (MeasurePotential p : activeBefore) {
            potentialByAccountKey.put(toAccountKey(p.getMeasureAccountCode(), p.getMeasureAccountName()), p);
        }

        for (SavePotentialExecutionItemRequest item : items) {
            String accountKey = toAccountKey(item.getMeasureAccountCode(), item.getMeasureAccountName());
            MeasurePotential existing = potentialByAccountKey.get(accountKey);
            if (existing == null) {
                // 신규 계정: Potential + 첫 번째 연도 Detail 생성 후 맵에 등록
                MeasurePotential created = createPotentialExecutionReturning(measure, item, userId, now);
                potentialByAccountKey.put(accountKey, created);
            } else {
                // 기존 계정(또는 이번 배치에서 이미 생성된 계정): Detail 추가·갱신
                item.setId(existing.getId());
                processPotentialExecution(existing, item, userId, now);
            }
        }

        // after 스냅샷 → 변경 있을 때만 히스토리 1건
        List<MeasurePotential> activeAfter = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        Map<Long, MeasurePotential> newPotentialById = toPotentialMap(activeAfter);
        Map<Long, List<MeasurePotentialDetail>> newDetailsByPotentialId = snapshotDetails(activeAfter);

        if (isAnyPotentialChanged(oldPotentialById, newPotentialById, oldDetailsByPotentialId, newDetailsByPotentialId)) {
            PotentialUpdateSnapshotResult snapshots = PotentialUpdateSnapshotResult.builder()
                    .measureId(nodeMeasureId)
                    .oldPotentialById(oldPotentialById)
                    .newPotentialById(newPotentialById)
                    .oldDetailsByPotentialId(oldDetailsByPotentialId)
                    .newDetailsByPotentialId(newDetailsByPotentialId)
                    .build();
            potentialHistoryRecorder.recordHistory(snapshots, userId, now);
        }

        log.info("[MassUpload] measure potentials saved (batch) | nodeMeasureId={} itemCount={}", nodeMeasureId, items.size());
    }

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

        // before 스냅샷: 업데이트 전 전체 활성 potential 상태 캡처
        List<MeasurePotential> activeBefore = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        Map<Long, MeasurePotential> oldPotentialById = toPotentialMap(activeBefore);
        Map<Long, List<MeasurePotentialDetail>> oldDetailsByPotentialId = snapshotDetails(activeBefore);

        Map<Long, MeasurePotential> potentialMap = activeBefore.stream()
                .collect(Collectors.toMap(MeasurePotential::getId, p -> p));

        for (SavePotentialExecutionItemRequest item : request.getPotentials()) {
            if (item.getId() == null) {
                createPotentialExecution(measure, item, userId, now);
            } else {
                MeasurePotential potential = getValidPotential(potentialMap, item.getId());
                processPotentialExecution(potential, item, userId, now);
            }
        }

        // after 스냅샷: 업데이트 후 전체 활성 potential 상태 캡처
        List<MeasurePotential> activeAfter = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        Map<Long, MeasurePotential> newPotentialById = toPotentialMap(activeAfter);
        Map<Long, List<MeasurePotentialDetail>> newDetailsByPotentialId = snapshotDetails(activeAfter);

        if (isAnyPotentialChanged(oldPotentialById, newPotentialById, oldDetailsByPotentialId, newDetailsByPotentialId)) {
            PotentialUpdateSnapshotResult snapshots = PotentialUpdateSnapshotResult.builder()
                    .measureId(nodeMeasureId)
                    .oldPotentialById(oldPotentialById)
                    .newPotentialById(newPotentialById)
                    .oldDetailsByPotentialId(oldDetailsByPotentialId)
                    .newDetailsByPotentialId(newDetailsByPotentialId)
                    .build();
            potentialHistoryRecorder.recordHistory(snapshots, userId, now);
        }

        log.info("[MassUpload] measure potentials saved | nodeMeasureId={} potentialSize={}", nodeMeasureId, potentialSize);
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
                                          String userId, LocalDateTime now) {
        createPotentialExecutionReturning(measure, item, userId, now);
    }

    /** {@link #createPotentialExecution}와 동일하지만 생성된 {@link MeasurePotential}을 반환한다 (배치용). */
    private MeasurePotential createPotentialExecutionReturning(NodeMeasure measure, SavePotentialExecutionItemRequest item,
                                                               String userId, LocalDateTime now) {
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
        log.debug("[MassUpload] potential created | measureId={} account={}", measure.getId(), item.getMeasureAccountCode());
        return savedPotential;
    }

    private static String toAccountKey(String accountCode, String accountName) {
        return accountCode + "||" + (accountName != null ? accountName : "");
    }

    private void processPotentialExecution(
            MeasurePotential potential,
            SavePotentialExecutionItemRequest item,
            String userId,
            LocalDateTime now) {

        List<MeasurePotentialDetail> originalDetails = measurePotentialDetailQueryPort
                .findByMeasurePotentialId(potential.getId());
        MeasurePotentialDetail originalDetail = originalDetails.stream()
                .filter(d -> d.getYear() != null && item.getYear() != null && d.getYear().equals(item.getYear()))
                .findFirst()
                .orElse(null);

        if (originalDetail == null) {
            // 동일 계정 Potential은 이미 있는데, 해당 연도 Detail 행만 아직 없음(예: 첫 연도 저장 후 다음 연도)
            createDetailForExistingPotential(potential, item, userId, now);
            return;
        }

        applyPotentialUpdateAndSave(originalDetail, item, userId, now);

        log.debug("[MassUpload] potential update | potentialId={} measureId={}", potential.getId(), potential.getNodeMeasureId());
    }

    /**
     * 기존 MeasurePotential에 새 연도 Detail 행만 추가한다. Executor가 연도별로 한 번씩 호출할 때 두 번째 연도부터 이 경로로 온다.
     */
    private void createDetailForExistingPotential(
            MeasurePotential potential,
            SavePotentialExecutionItemRequest item,
            String userId,
            LocalDateTime now) {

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

    private boolean isAnyPotentialChanged(
            Map<Long, MeasurePotential> oldPotentialById,
            Map<Long, MeasurePotential> newPotentialById,
            Map<Long, List<MeasurePotentialDetail>> oldDetailsByPotentialId,
            Map<Long, List<MeasurePotentialDetail>> newDetailsByPotentialId) {
        for (Long potentialId : newPotentialById.keySet()) {
            if (!oldPotentialById.containsKey(potentialId)) {
                return true; // 신규 potential
            }
            List<MeasurePotentialDetail> newDetails = newDetailsByPotentialId.getOrDefault(potentialId, List.of());
            Map<Long, MeasurePotentialDetail> oldDetailMap = toDetailMap(oldDetailsByPotentialId.getOrDefault(potentialId, List.of()));
            for (MeasurePotentialDetail newDetail : newDetails) {
                MeasurePotentialDetail oldDetail = oldDetailMap.get(newDetail.getId());
                if (oldDetail == null || isDetailChanged(oldDetail, newDetail)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isDetailChanged(MeasurePotentialDetail orig, MeasurePotentialDetail newDetail) {
        return isAmountChanged(orig.getAmountJan(), newDetail.getAmountJan())
                || isAmountChanged(orig.getAmountFeb(), newDetail.getAmountFeb())
                || isAmountChanged(orig.getAmountMar(), newDetail.getAmountMar())
                || isAmountChanged(orig.getAmountApr(), newDetail.getAmountApr())
                || isAmountChanged(orig.getAmountMay(), newDetail.getAmountMay())
                || isAmountChanged(orig.getAmountJun(), newDetail.getAmountJun())
                || isAmountChanged(orig.getAmountJul(), newDetail.getAmountJul())
                || isAmountChanged(orig.getAmountAug(), newDetail.getAmountAug())
                || isAmountChanged(orig.getAmountSep(), newDetail.getAmountSep())
                || isAmountChanged(orig.getAmountOct(), newDetail.getAmountOct())
                || isAmountChanged(orig.getAmountNov(), newDetail.getAmountNov())
                || isAmountChanged(orig.getAmountDec(), newDetail.getAmountDec())
                || isAmountChanged(orig.getTotalAmount(), newDetail.getTotalAmount());
    }

    private static boolean isAmountChanged(BigDecimal orig, BigDecimal newVal) {
        if (orig == null && newVal == null) return false;
        if (orig == null || newVal == null) return true;
        return orig.compareTo(newVal) != 0;
    }

    private static Map<Long, MeasurePotentialDetail> toDetailMap(List<MeasurePotentialDetail> details) {
        Map<Long, MeasurePotentialDetail> map = new java.util.LinkedHashMap<>();
        for (MeasurePotentialDetail d : details) {
            if (d.getId() != null) {
                map.put(d.getId(), d);
            }
        }
        return map;
    }

    private Map<Long, MeasurePotential> toPotentialMap(List<MeasurePotential> potentials) {
        return potentials.stream()
                .collect(Collectors.toMap(MeasurePotential::getId, p -> p));
    }

    /**
     * JPA 1차 캐시로 인한 before 스냅샷 오염 방지: entity 참조 대신 비교 필드만 복사한 새 객체로 저장.
     * 이후 applyPotentialUpdateAndSave 에서 원본 entity를 수정해도 before 스냅샷은 불변으로 유지된다.
     */
    private Map<Long, List<MeasurePotentialDetail>> snapshotDetails(List<MeasurePotential> potentials) {
        if (potentials.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = potentials.stream().map(MeasurePotential::getId).toList();
        return measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(ids)
                .stream()
                .map(MassUploadPotentialExecutionPersistService::snapshotDetail)
                .collect(Collectors.groupingBy(MeasurePotentialDetail::getMeasurePotentialId));
    }

    private static MeasurePotentialDetail snapshotDetail(MeasurePotentialDetail d) {
        MeasurePotentialDetail s = new MeasurePotentialDetail();
        s.setId(d.getId());
        s.setMeasurePotentialId(d.getMeasurePotentialId());
        s.setYear(d.getYear());
        s.setAmountJan(d.getAmountJan());
        s.setAmountFeb(d.getAmountFeb());
        s.setAmountMar(d.getAmountMar());
        s.setAmountApr(d.getAmountApr());
        s.setAmountMay(d.getAmountMay());
        s.setAmountJun(d.getAmountJun());
        s.setAmountJul(d.getAmountJul());
        s.setAmountAug(d.getAmountAug());
        s.setAmountSep(d.getAmountSep());
        s.setAmountOct(d.getAmountOct());
        s.setAmountNov(d.getAmountNov());
        s.setAmountDec(d.getAmountDec());
        s.setTotalAmount(d.getTotalAmount());
        return s;
    }
}
