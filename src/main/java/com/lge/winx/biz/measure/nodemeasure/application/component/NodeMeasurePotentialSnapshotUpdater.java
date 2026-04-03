package com.lge.winx.biz.measure.nodemeasure.application.component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanDetailItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeSnapshot;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialUpdateSnapshotResult;
import com.lge.winx.biz.measure.potential.application.common.PotentialDataConvertWithFx;
import com.lge.winx.biz.measure.potential.application.common.PotentialMonthlyTotalUtil;
import com.lge.winx.biz.measure.potential.application.dto.PotentialDetailAmounts;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasurePotentialDetailRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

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
        boolean currencyChanged = fromCurrencyCode != null && toCurrencyCode != null && !fromCurrencyCode.equals(toCurrencyCode);
        log.info(
                "[potential-snapshot] updatePotential | measureId={} commandFrom={} commandTo={} measureCurrency={} currencyChanged={} changeCount={}",
                measureId,
                fromCurrencyCode,
                toCurrencyCode,
                measure.getCurrencyCode(),
                currencyChanged,
                changes != null ? changes.size() : 0);
        if (changes != null && !changes.isEmpty()) {
            processChanges(measureId, measure, changes, regId);
        }
        if (currencyChanged) {
            applyUnitScaleToExistingDetails(fromCurrencyCode, toCurrencyCode, oldPotentialById, regId);
        }

        Map<Long, MeasurePotential> newPotentialById = snapshotPotentialById(measureId);
        Map<Long, List<MeasurePotentialDetail>> newDetailsByPotentialId = snapshotDetailsByPotentialId(newPotentialById);
        PotentialUpdateSnapshotResult result = PotentialUpdateSnapshotResult.builder()
                .measureId(measureId)
                .oldPotentialById(oldPotentialById)
                .newPotentialById(newPotentialById)
                .oldDetailsByPotentialId(oldDetailsByPotentialId)
                .newDetailsByPotentialId(newDetailsByPotentialId)
                .currencyChanged(currencyChanged)
                .build();
        log.info("[potential-snapshot] updatePotential done | measureId={} hasDiff={}",
                measureId, result.hasPotentialOrDetailChanges());
        return result;
    }

    /**
     * 통화 변경 시: 이미 존재하던 {@link MeasurePotentialDetail} 전건에 from→to 환율만 적용한다.
     * 플랜 금액을 실행으로 복사하지 않는다. 신규 계정(실행에 없음)은 {@link #processChanges}의 insert 이후
     * 요청 detail 금액 그대로 적재된다(환율 미적용).
     */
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

    /**
     * 통화 단위 변환: 기존 DB 데이터({@code oldPotentialById} 키 기준)의 {@link MeasurePotentialDetail} 금액에
     * from→to 단위 배율(KRW=백만원, USD/EUR=K)을 적용한다. 신규 insert 건은 대상이 아니다.
     * <ul>
     *   <li>KRW → USD/EUR: ÷ 1,000 (배율 0.001)</li>
     *   <li>USD/EUR → KRW: × 1,000 (배율 1,000)</li>
     *   <li>USD ↔ EUR: no-op (배율 동일)</li>
     * </ul>
     */
    private void applyUnitScaleToExistingDetails(String fromCurrencyCode, String toCurrencyCode,
            Map<Long, MeasurePotential> oldPotentialById, String regId) {
        log.debug("[potential-unit-scale] entry | from={} to={} oldPotentialCount={}",
                fromCurrencyCode, toCurrencyCode,
                oldPotentialById == null ? "null" : oldPotentialById.size());
        if (oldPotentialById == null || oldPotentialById.isEmpty()) {
            log.debug("[potential-unit-scale] skip — oldPotentialById is null or empty");
            return;
        }
        BigDecimal scaleFactor = resolveUnitScaleFactor(fromCurrencyCode, toCurrencyCode);
        log.debug("[potential-unit-scale] scaleFactor={}", scaleFactor);
        if (BigDecimal.ONE.compareTo(scaleFactor) == 0) {
            log.debug("[potential-unit-scale] skip — scaleFactor is 1 (same unit group, no-op)");
            return;
        }
        List<Long> potentialIds = new ArrayList<>(oldPotentialById.keySet());
        log.debug("[potential-unit-scale] querying details for potentialIds={}", potentialIds);
        List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort
                .findByMeasurePotentialIdIn(potentialIds);
        log.debug("[potential-unit-scale] detailCount={}", details.size());
        if (details.isEmpty()) {
            log.debug("[potential-unit-scale] skip — no details found");
            return;
        }
        LocalDateTime now = AppClock.nowDateTime();
        for (MeasurePotentialDetail detail : details) {
            BigDecimal beforeJan = detail.getAmountJan();
            BigDecimal beforeTotal = detail.getTotalAmount();
            scaleDetailAmounts(detail, scaleFactor);
            log.debug("[potential-unit-scale] detailId={} year={} jan: {} → {} total: {} → {}",
                    detail.getId(), detail.getYear(),
                    beforeJan, detail.getAmountJan(),
                    beforeTotal, detail.getTotalAmount());
            detail.setUpdId(regId);
            detail.setUpdDtm(now);
        }

        log.debug("details : {}", details);
        measurePotentialDetailRepository.saveAll(details);
        log.info("[potential-unit-scale] saved | from={} to={} factor={} detailCount={}",
                fromCurrencyCode, toCurrencyCode, scaleFactor, details.size());
    }

    private BigDecimal resolveUnitScaleFactor(String fromCurrencyCode, String toCurrencyCode) {
        long fromUnit = resolveUnitMultiplier(fromCurrencyCode);
        long toUnit = resolveUnitMultiplier(toCurrencyCode);
        if (fromUnit == toUnit) {
            return BigDecimal.ONE;
        }
        return BigDecimal.valueOf(toUnit).divide(BigDecimal.valueOf(fromUnit), 10, RoundingMode.HALF_UP);
    }

    private long resolveUnitMultiplier(String currencyCode) {
        return CurrencyCode.KRW == CurrencyCode.fromCode(currencyCode) ? 1_000_000L : 1_000L;
    }

    private void scaleDetailAmounts(MeasurePotentialDetail detail, BigDecimal factor) {
        detail.setAmountJan(scaleAmount(detail.getAmountJan(), factor));
        detail.setAmountFeb(scaleAmount(detail.getAmountFeb(), factor));
        detail.setAmountMar(scaleAmount(detail.getAmountMar(), factor));
        detail.setAmountApr(scaleAmount(detail.getAmountApr(), factor));
        detail.setAmountMay(scaleAmount(detail.getAmountMay(), factor));
        detail.setAmountJun(scaleAmount(detail.getAmountJun(), factor));
        detail.setAmountJul(scaleAmount(detail.getAmountJul(), factor));
        detail.setAmountAug(scaleAmount(detail.getAmountAug(), factor));
        detail.setAmountSep(scaleAmount(detail.getAmountSep(), factor));
        detail.setAmountOct(scaleAmount(detail.getAmountOct(), factor));
        detail.setAmountNov(scaleAmount(detail.getAmountNov(), factor));
        detail.setAmountDec(scaleAmount(detail.getAmountDec(), factor));
        detail.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(detail));
    }

    private BigDecimal scaleAmount(BigDecimal value, BigDecimal factor) {
        if (value == null) {
            return null;
        }
        return value.multiply(factor).setScale(4, RoundingMode.HALF_UP);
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

    /** 실행에 없던 신규 계정: 요청 detailList 금액을 그대로 저장(통화 변경 시에도 환율 재적용 없음). */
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
        detail.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(req));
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
                .totalAmount(PotentialMonthlyTotalUtil.sumMonthly(req))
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
        detail.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(a));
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
                .totalAmount(PotentialMonthlyTotalUtil.sumMonthly(d))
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
        return MeasurePotentialSnapshotUtil.mapPotentialById(
                measurePotentialQueryPort.findActiveByNodeMeasureId(measureId));
    }

    private Map<Long, List<MeasurePotentialDetail>> snapshotDetailsByPotentialId(Map<Long, MeasurePotential> potentialById) {
        if (potentialById.isEmpty()) {
            return Map.of();
        }
        List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(
                potentialById.keySet().stream().toList());
        return MeasurePotentialSnapshotUtil.detailsGroupedByPotentialId(potentialById.keySet(), details);
    }
}

