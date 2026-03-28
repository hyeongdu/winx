package com.lge.winx.biz.measure.nodemeasure.application.component;

import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanDetailItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeSnapshot;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialUpdateSnapshotResult;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class NodeMeasurePotentialSnapshotUpdater {

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialCommandPort measurePotentialCommandPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasurePotentialDetailRepository measurePotentialDetailRepository;
    private final PotentialDataConvertWithFx potentialDataConvertWithFx;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    public PotentialUpdateSnapshotResult updatePotential(PotentialPlanUpdateCommand command, String regId) {
        if (command == null || command.getMeasureId() == null) {
            return PotentialUpdateSnapshotResult.builder()
                    .measureId(null)
                    .oldPotentialById(Map.of())
                    .newPotentialById(Map.of())
                    .oldDetailsByPotentialId(Map.of())
                    .newDetailsByPotentialId(Map.of())
                    .build();
        }

        Long measureId = command.getMeasureId();
        String fromCurrencyCode = command.getFromCurrencyCode();
        String toCurrencyCode = command.getToCurrencyCode();
        Map<Long, PotentialPlanChangeDto> changes = command.getChanges();
        Map<Long, MeasurePotential> oldPotentialById = snapshotPotentialById(measureId);
        Map<Long, List<MeasurePotentialDetail>> oldDetailsByPotentialId = snapshotDetailsByPotentialId(oldPotentialById);

        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + measureId));

        if (fromCurrencyCode != null && toCurrencyCode != null && !fromCurrencyCode.equals(toCurrencyCode)) {
            applyCurrencyChange(measureId, measure, fromCurrencyCode, toCurrencyCode, regId);
        }
        if (changes != null && !changes.isEmpty()) {
            processChanges(measureId, measure, changes, regId);
        }

        Map<Long, MeasurePotential> newPotentialById = snapshotPotentialById(measureId);
        Map<Long, List<MeasurePotentialDetail>> newDetailsByPotentialId = snapshotDetailsByPotentialId(newPotentialById);
        return PotentialUpdateSnapshotResult.builder()
                .measureId(measureId)
                .oldPotentialById(oldPotentialById)
                .newPotentialById(newPotentialById)
                .oldDetailsByPotentialId(oldDetailsByPotentialId)
                .newDetailsByPotentialId(newDetailsByPotentialId)
                .build();
    }

    private void applyCurrencyChange(Long measureId, NodeMeasure measure, String fromCurrencyCode, String toCurrencyCode,
            String regId) {
        List<MeasurePotentialDetail> details = getPotentialDetails(measureId, fromCurrencyCode, toCurrencyCode, regId);
        if (details == null) {
            return;
        }

        List<PotentialDetailAmounts> convertedList = potentialDataConvertWithFx.convertList(
                details.stream().map(NodeMeasurePotentialSnapshotUpdater::fromDetail).toList(),
                measure.getNodeBusinessId(), fromCurrencyCode, toCurrencyCode);

        Map<Long, MeasurePotentialDetail> detailById = details.stream()
                .collect(java.util.stream.Collectors.toMap(MeasurePotentialDetail::getId, d -> d));
        LocalDateTime now = AppClock.nowDateTime();
        for (PotentialDetailAmounts a : convertedList) {
            if (a.getId() == null) {
                continue;
            }
            MeasurePotentialDetail detail = detailById.get(a.getId());
            if (detail == null) {
                continue;
            }
            applyAmounts(detail, a);
            detail.setUpdId(regId);
            detail.setUpdDtm(now);
        }
        measurePotentialDetailRepository.saveAll(details);
    }

    private List<MeasurePotentialDetail> getPotentialDetails(Long measureId, String fromCurrencyCode,
            String toCurrencyCode, String regId) {
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(measureId);
        if (potentials.isEmpty()) {
            log.warn("CHECK!! 통화 변경 대상 MeasurePotential 없음. regId:{}, measureId: {}, fromCurrencyCode: {}, toCurrencyCode: {}",
                    regId, measureId, fromCurrencyCode, toCurrencyCode);
            return null;
        }
        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(potentialIds);
        if (details.isEmpty()) {
            log.warn("CHECK!! 통화 변경 대상 MeasurePotentialDetail 없음. regId:{}, measureId: {}, fromCurrencyCode: {}, toCurrencyCode: {}",
                    regId, measureId, fromCurrencyCode, toCurrencyCode);
            return null;
        }
        return details;
    }

    private void processChanges(Long measureId, NodeMeasure measure, Map<Long, PotentialPlanChangeDto> changes, String regId) {
        for (PotentialPlanChangeDto change : changes.values()) {
            PotentialPlanChangeSnapshot prev = change.getPrev();
            PotentialPlanChangeSnapshot current = change.getCurrent();
            if (prev == null && current != null) {
                insertNewPotential(measureId, current, regId);
            } else if (prev != null && current != null) {
                updatePotential(prev, current, regId, measure);
            }
        }
    }

    private void insertNewPotential(Long measureId, PotentialPlanChangeSnapshot current, String regId) {
        List<MeasurePotential> existing = measurePotentialQueryPort.findActiveByNodeMeasureId(measureId);
        if (isPotentialDuplicate(existing, current.getAccountCode(), current.getAccountName())) {
            return;
        }

        LocalDateTime now = AppClock.nowDateTime();
        MeasurePotential potential = new MeasurePotential();
        potential.setNodeMeasureId(measureId);
        potential.setMeasureAccountCode(current.getAccountCode());
        potential.setMeasureAccountName(current.getAccountName());
        potential.setIsActive(true);
        potential.setRegId(regId);
        potential.setRegDtm(now);
        MeasurePotential saved = measurePotentialCommandPort.save(potential);

        if (current.getDetailList() == null) {
            return;
        }
        List<MeasurePotentialDetail> newDetails = current.getDetailList().stream()
                .map(item -> toDetailEntity(saved.getId(), item, regId, now))
                .toList();
        measurePotentialDetailRepository.saveAll(newDetails);
    }

    private void updatePotential(PotentialPlanChangeSnapshot prev, PotentialPlanChangeSnapshot current, String regId,
            NodeMeasure measure) {
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(measure.getId());
        LocalDateTime now = AppClock.nowDateTime();
        potentials.stream()
                .filter(p -> Objects.equals(p.getId(), current.getPotentialPlanId())
                        || Objects.equals(p.getMeasureAccountCode(), prev.getAccountCode()))
                .findFirst()
                .ifPresent(potential -> {
                    List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort
                            .findByMeasurePotentialIdIn(List.of(potential.getId()));
                    potential.setMeasureAccountCode(current.getAccountCode());
                    potential.setMeasureAccountName(current.getAccountName());
                    potential.setUpdId(regId);
                    potential.setUpdDtm(now);
                    measurePotentialCommandPort.save(potential);
                    syncPotentialDetails(potential, details, current.getDetailList(), regId, now);
                });
    }

    private void syncPotentialDetails(MeasurePotential potential, List<MeasurePotentialDetail> existingDetails,
            List<PotentialPlanDetailItemRequest> requestDetails, String regId, LocalDateTime now) {
        if (requestDetails == null || requestDetails.isEmpty()) {
            return;
        }
        Map<Long, MeasurePotentialDetail> existingById = existingDetails.stream()
                .collect(java.util.stream.Collectors.toMap(MeasurePotentialDetail::getId, d -> d));
        Map<Integer, MeasurePotentialDetail> existingByYear = existingDetails.stream()
                .collect(java.util.stream.Collectors.toMap(MeasurePotentialDetail::getYear, d -> d, (a, b) -> a));

        java.util.List<MeasurePotentialDetail> toSave = new java.util.ArrayList<>();
        for (PotentialPlanDetailItemRequest req : requestDetails) {
            MeasurePotentialDetail original = null;
            if (req.getPotentialPlanDetailId() != null) {
                original = existingById.get(req.getPotentialPlanDetailId());
            }
            if (original == null && req.getYear() != null) {
                original = existingByYear.get(req.getYear());
            }
            if (original == null) {
                measurePotentialDetailRepository.save(toDetailEntity(potential.getId(), req, regId, now));
                continue;
            }
            applyAmounts(original, fromDetailRequest(req, original.getId()));
            original.setUpdId(regId);
            original.setUpdDtm(now);
            toSave.add(original);
        }
        if (!toSave.isEmpty()) {
            measurePotentialDetailRepository.saveAll(toSave);
        }
    }

    private MeasurePotentialDetail toDetailEntity(Long potentialId, PotentialPlanDetailItemRequest req, String regId,
            LocalDateTime now) {
        MeasurePotentialDetail detail = new MeasurePotentialDetail();
        detail.setMeasurePotentialId(potentialId);
        detail.setYear(req.getYear());
        detail.setAmountJan(req.getAmountJan());
        detail.setAmountFeb(req.getAmountFeb());
        detail.setAmountMar(req.getAmountMar());
        detail.setAmountApr(req.getAmountApr());
        detail.setAmountMay(req.getAmountMay());
        detail.setAmountJun(req.getAmountJun());
        detail.setAmountJul(req.getAmountJul());
        detail.setAmountAug(req.getAmountAug());
        detail.setAmountSep(req.getAmountSep());
        detail.setAmountOct(req.getAmountOct());
        detail.setAmountNov(req.getAmountNov());
        detail.setAmountDec(req.getAmountDec());
        detail.setTotalAmount(req.getTotalAmount());
        detail.setRegId(regId);
        detail.setRegDtm(now);
        return detail;
    }

    private PotentialDetailAmounts fromDetailRequest(PotentialPlanDetailItemRequest req, Long detailId) {
        return PotentialDetailAmounts.builder()
                .id(detailId)
                .year(req.getYear())
                .amountJan(req.getAmountJan())
                .amountFeb(req.getAmountFeb())
                .amountMar(req.getAmountMar())
                .amountApr(req.getAmountApr())
                .amountMay(req.getAmountMay())
                .amountJun(req.getAmountJun())
                .amountJul(req.getAmountJul())
                .amountAug(req.getAmountAug())
                .amountSep(req.getAmountSep())
                .amountOct(req.getAmountOct())
                .amountNov(req.getAmountNov())
                .amountDec(req.getAmountDec())
                .totalAmount(req.getTotalAmount())
                .build();
    }

    private static void applyAmounts(MeasurePotentialDetail detail, PotentialDetailAmounts a) {
        detail.setAmountJan(a.getAmountJan());
        detail.setAmountFeb(a.getAmountFeb());
        detail.setAmountMar(a.getAmountMar());
        detail.setAmountApr(a.getAmountApr());
        detail.setAmountMay(a.getAmountMay());
        detail.setAmountJun(a.getAmountJun());
        detail.setAmountJul(a.getAmountJul());
        detail.setAmountAug(a.getAmountAug());
        detail.setAmountSep(a.getAmountSep());
        detail.setAmountOct(a.getAmountOct());
        detail.setAmountNov(a.getAmountNov());
        detail.setAmountDec(a.getAmountDec());
        detail.setTotalAmount(a.getTotalAmount());
    }

    private static PotentialDetailAmounts fromDetail(MeasurePotentialDetail d) {
        return PotentialDetailAmounts.builder()
                .id(d.getId())
                .year(d.getYear())
                .amountJan(d.getAmountJan())
                .amountFeb(d.getAmountFeb())
                .amountMar(d.getAmountMar())
                .amountApr(d.getAmountApr())
                .amountMay(d.getAmountMay())
                .amountJun(d.getAmountJun())
                .amountJul(d.getAmountJul())
                .amountAug(d.getAmountAug())
                .amountSep(d.getAmountSep())
                .amountOct(d.getAmountOct())
                .amountNov(d.getAmountNov())
                .amountDec(d.getAmountDec())
                .totalAmount(d.getTotalAmount())
                .build();
    }

    /**
     * 기타(KPIs) 자식 코드(AC0052)는 동일 accountCode가 여러 건 존재할 수 있으므로 accountName까지 함께 중복 여부를 판단한다.
     * 그 외 코드는 accountCode만으로 판단한다.
     */
    private boolean isPotentialDuplicate(List<MeasurePotential> existing, String accountCode, String accountName) {
        boolean isOthersKpisChild = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode()
                .equals(accountCode);
        return existing.stream().anyMatch(p -> {
            if (!Objects.equals(p.getMeasureAccountCode(), accountCode)) {
                return false;
            }
            if (isOthersKpisChild) {
                return Objects.equals(p.getMeasureAccountName(), accountName);
            }
            return true;
        });
    }

    private Map<Long, MeasurePotential> snapshotPotentialById(Long measureId) {
        Map<Long, MeasurePotential> map = new LinkedHashMap<>();
        for (MeasurePotential p : measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)) {
            map.put(p.getId(), copyPotential(p));
        }
        return map;
    }

    private Map<Long, List<MeasurePotentialDetail>> snapshotDetailsByPotentialId(Map<Long, MeasurePotential> potentialById) {
        Map<Long, List<MeasurePotentialDetail>> map = new LinkedHashMap<>();
        if (potentialById.isEmpty()) {
            return map;
        }
        List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(
                potentialById.keySet().stream().toList());
        for (Long potentialId : potentialById.keySet()) {
            List<MeasurePotentialDetail> copied = details.stream()
                    .filter(d -> Objects.equals(d.getMeasurePotentialId(), potentialId))
                    .map(this::copyDetail)
                    .toList();
            map.put(potentialId, copied);
        }
        return map;
    }

    private MeasurePotential copyPotential(MeasurePotential src) {
        MeasurePotential p = new MeasurePotential();
        p.setId(src.getId());
        p.setNodeMeasureId(src.getNodeMeasureId());
        p.setMeasureAccountCode(src.getMeasureAccountCode());
        p.setMeasureAccountName(src.getMeasureAccountName());
        p.setIsActive(src.getIsActive());
        return p;
    }

    private MeasurePotentialDetail copyDetail(MeasurePotentialDetail src) {
        MeasurePotentialDetail d = new MeasurePotentialDetail();
        d.setId(src.getId());
        d.setMeasurePotentialId(src.getMeasurePotentialId());
        d.setYear(src.getYear());
        d.setAmountJan(src.getAmountJan());
        d.setAmountFeb(src.getAmountFeb());
        d.setAmountMar(src.getAmountMar());
        d.setAmountApr(src.getAmountApr());
        d.setAmountMay(src.getAmountMay());
        d.setAmountJun(src.getAmountJun());
        d.setAmountJul(src.getAmountJul());
        d.setAmountAug(src.getAmountAug());
        d.setAmountSep(src.getAmountSep());
        d.setAmountOct(src.getAmountOct());
        d.setAmountNov(src.getAmountNov());
        d.setAmountDec(src.getAmountDec());
        d.setTotalAmount(src.getTotalAmount());
        return d;
    }
}

