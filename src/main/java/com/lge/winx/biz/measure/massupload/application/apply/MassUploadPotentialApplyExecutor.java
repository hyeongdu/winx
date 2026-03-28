package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadPotentialAccountRules;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Potential 시트 저장. IL1: Plan 컬럼만 → {@code measure_potential_plan*}. IL2: Plan 패스 동일,
 * Implementation 패스는 실행 축({@code measure_potential*})에 반영하며 Plan 연도 합계는
 * 실행 행이 없으면 Plan 상세에서 읽는다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadPotentialApplyExecutor {

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MassUploadMeasurePotentialPlanPersistService massUploadMeasurePotentialPlanPersistService;
    private final MassUploadPotentialExecutionPersistService massUploadPotentialExecutionPersistService;

    private enum PotentialSheetAmountMode {
        /** "(Plan)" 이 포함된 월 헤더(또는 연도 단일 컬럼) — IL1·IL2 선행 */
        PLAN_ONLY,
        /** 비-Plan 월만 합산 후, 기존 {@code MeasurePotentialDetail#totalAmount} 에 가산 — IL2 후행 */
        IMPLEMENTATION_ONLY
    }

    void applyPlanPotentialRows(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                Map<String, MeasureAccount> accountByNameEn) {
        applyPotentialRowsInternal(trackingId, measure, dto, accountByNameEn, PotentialSheetAmountMode.PLAN_ONLY);
    }

    void applyImplementationPotentialRows(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                          Map<String, MeasureAccount> accountByNameEn) {
        applyPotentialRowsInternal(trackingId, measure, dto, accountByNameEn,
                PotentialSheetAmountMode.IMPLEMENTATION_ONLY);
    }

    private void applyPotentialRowsInternal(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                            Map<String, MeasureAccount> accountByNameEn,
                                            PotentialSheetAmountMode amountMode) {
        if (dto.getPotentialRows() == null || dto.getPotentialRows().isEmpty()) {
            return;
        }
        Long nodeMeasureId = measure.getId();
        Integer startYear = measure.getStartYear();
        Integer endYear = measure.getEndYear();
        if (startYear == null || endYear == null) {
            return;
        }

        if (amountMode == PotentialSheetAmountMode.IMPLEMENTATION_ONLY) {
            applyImplementationPotentialRowsBatch(trackingId, measure, dto, accountByNameEn, nodeMeasureId, startYear, endYear);
        } else {
            applyPlanPotentialRowsPerYear(trackingId, measure, dto, accountByNameEn, nodeMeasureId, startYear, endYear);
        }
    }

    /**
     * IL1 Plan 패스 — 계정·연도별로 저장한다. Plan은 히스토리를 기록하지 않으므로 per-year 호출 유지.
     */
    private void applyPlanPotentialRowsPerYear(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                               Map<String, MeasureAccount> accountByNameEn,
                                               Long nodeMeasureId, int startYear, int endYear) {
        List<MeasurePotentialPlan> existingPlans =
                new ArrayList<>(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId));

        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            AccountCodeName acn = resolveAccountCodeName(row, accountByNameEn);
            if (acn == null) {
                continue;
            }
            String accountCode = acn.code();
            String accountName = acn.name();

            Optional<MeasurePotentialPlan> planOpt = existingPlans.stream()
                    .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                            && ((accountName == null && p.getMeasureAccountName() == null)
                            || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                    .findFirst();
            List<MeasurePotentialPlanDetail> existingPlanDetails = planOpt
                    .map(p -> measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(p.getId()))
                    .orElse(List.of());

            BigDecimal amountMultiplier = MassUploadCurrencyResolver.getPotentialAmountMultiplier(
                    MassUploadCurrencyResolver.coalesceMeasureCurrency(measure.getCurrencyCode()));

            for (int year = startYear; year <= endYear; year++) {
                final int yearVal = year;
                BigDecimal planPart = row.getCells() == null
                        ? null
                        : MassUploadApplyCellSupport.sumYearAmountFromCells(row.getCells(), year, true);
                if (planPart == null) {
                    planPart = BigDecimal.ZERO;
                }
                BigDecimal totalAmount = planPart.multiply(amountMultiplier);

                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setMeasureAccountCode(accountCode);
                item.setMeasureAccountName(accountName);
                item.setYear(yearVal);
                item.setTotalAmount(totalAmount);
                if (planOpt.isPresent()) {
                    item.setId(planOpt.get().getId());
                    existingPlanDetails.stream()
                            .filter(d -> d.getYear() != null && d.getYear().equals(yearVal))
                            .findFirst()
                            .ifPresent(d -> item.setDetailId(d.getId()));
                }
                MassUploadApplyCellSupport.applyPlanMonthAmountsScaled(item, row.getCells(), yearVal, amountMultiplier);

                SavePotentialExecutionRequest req = new SavePotentialExecutionRequest();
                req.setNodeMeasureId(nodeMeasureId);
                req.setPotentials(List.of(item));
                log.debug("[MassUpload] saving plan potential | trackingId={} nodeMeasureId={} accountCode={} year={}",
                        trackingId, nodeMeasureId, accountCode, yearVal);
                massUploadMeasurePotentialPlanPersistService.savePlanPotentialsForMassUpload(req);

                if (planOpt.isEmpty()) {
                    Optional<MeasurePotentialPlan> created = measurePotentialPlanQueryPort
                            .findActiveByNodeMeasureId(nodeMeasureId).stream()
                            .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                                    && ((accountName == null && p.getMeasureAccountName() == null)
                                    || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                            .filter(p -> measurePotentialPlanDetailQueryPort
                                    .findByMeasurePotentialPlanId(p.getId()).stream()
                                    .anyMatch(d -> d.getYear() != null && d.getYear().equals(yearVal)))
                            .findFirst();
                    if (created.isPresent()) {
                        planOpt = created;
                        existingPlans.add(created.get());
                        existingPlanDetails = measurePotentialPlanDetailQueryPort
                                .findByMeasurePotentialPlanId(created.get().getId());
                    }
                }
            }
        }
        log.debug("[MassUpload] plan potentials saved | trackingId={} rows={}", trackingId, dto.getPotentialRows().size());
    }

    /**
     * IL2 Implementation 패스 — 모든 계정·연도 items를 먼저 조립한 뒤 <b>1회</b>만 저장한다.
     * 히스토리도 before/after 스냅샷 1쌍으로 버전 1개만 생성된다.
     */
    private void applyImplementationPotentialRowsBatch(String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto,
                                                       Map<String, MeasureAccount> accountByNameEn,
                                                       Long nodeMeasureId, int startYear, int endYear) {
        List<MeasurePotential> existingPotentials =
                new ArrayList<>(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId));

        List<SavePotentialExecutionItemRequest> allItems = new ArrayList<>();

        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            AccountCodeName acn = resolveAccountCodeName(row, accountByNameEn);
            if (acn == null) {
                continue;
            }
            String accountCode = acn.code();
            String accountName = acn.name();

            Optional<MeasurePotential> potentialOpt = existingPotentials.stream()
                    .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                            && ((accountName == null && p.getMeasureAccountName() == null)
                            || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                    .findFirst();
            // 기존 potential의 detail 목록은 totalAmount 기준(base) 계산에 사용
            List<MeasurePotentialDetail> existingDetails = potentialOpt
                    .map(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()))
                    .orElse(List.of());

            BigDecimal amountMultiplier = MassUploadCurrencyResolver.getPotentialAmountMultiplier(
                    MassUploadCurrencyResolver.coalesceMeasureCurrency(measure.getCurrencyCode()));

            for (int year = startYear; year <= endYear; year++) {
                final int yearVal = year;
                BigDecimal base = existingDetails.stream()
                        .filter(d -> d.getYear() != null && d.getYear().equals(yearVal))
                        .findFirst()
                        .map(d -> d.getTotalAmount() != null ? d.getTotalAmount() : BigDecimal.ZERO)
                        .orElse(BigDecimal.ZERO);
                if (base.compareTo(BigDecimal.ZERO) == 0) {
                    base = findPlanDetailTotalForYear(nodeMeasureId, accountCode, accountName, yearVal);
                }
                BigDecimal execRaw = row.getCells() == null
                        ? null
                        : MassUploadApplyCellSupport.sumYearAmountFromCellsExecutionOnly(row.getCells(), year);
                if (execRaw == null) {
                    execRaw = BigDecimal.ZERO;
                }
                BigDecimal totalAmount = base.add(execRaw.multiply(amountMultiplier));

                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setMeasureAccountCode(accountCode);
                item.setMeasureAccountName(accountName);
                item.setYear(yearVal);
                item.setTotalAmount(totalAmount);
                // 기존 potential이 있으면 ID 설정 — 서비스가 detail 추가/갱신을 처리
                // 신규(id=null)는 배치 서비스가 계정 키 기준으로 potential 1개 생성 후 나머지 연도는 detail로 추가
                item.setId(potentialOpt.map(MeasurePotential::getId).orElse(null));
                MassUploadApplyCellSupport.applyExecutionMonthAmountsScaled(item, row.getCells(), yearVal, amountMultiplier);
                allItems.add(item);
            }
        }

        if (!allItems.isEmpty()) {
            log.debug("[MassUpload] saving impl potentials batch | trackingId={} nodeMeasureId={} itemCount={}",
                    trackingId, nodeMeasureId, allItems.size());
            massUploadPotentialExecutionPersistService.saveAllPotentialsForMassUpload(nodeMeasureId, allItems);
        }
        log.debug("[MassUpload] impl potentials saved | trackingId={} rows={}", trackingId, dto.getPotentialRows().size());
    }

    /**
     * 시트 행에서 account code/name을 추출한다. 유효하지 않으면 null 반환.
     */
    private AccountCodeName resolveAccountCodeName(PotentialUploadRowDto row, Map<String, MeasureAccount> accountByNameEn) {
        String accountLarge = MassUploadApplyCellSupport.cellPotential(row, MassUploadHeader.ACCOUNT_LARGE);
        String account2 = MassUploadApplyCellSupport.cellPotential(row, MassUploadHeader.ACCOUNT2);
        if (MassUploadPotentialAccountRules.isOthersKpisAccountLarge(accountLarge)) {
            if (account2 == null || account2.isBlank()) {
                return null;
            }
            return new AccountCodeName(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode(), account2.trim());
        }
        MeasureAccount account = account2 != null && !account2.isBlank()
                ? accountByNameEn.get(account2.trim().toLowerCase())
                : null;
        if (account == null || account.getCode() == null || account.getCode().isBlank()) {
            return null;
        }
        String code = account.getCode().trim();
        if (MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode().equals(code)
                || MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode().equals(code)) {
            return new AccountCodeName(MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode(), account2.trim());
        }
        return new AccountCodeName(code, null);
    }

    private record AccountCodeName(String code, String name) {}

    /**
     * IL2 Implementation 패스: 실행 Potential에 해당 연도 행이 아직 없으면, 같은 계정의 Plan Potential 연도 합계를 기준으로 삼는다.
     */
    private BigDecimal findPlanDetailTotalForYear(
            Long nodeMeasureId,
            String accountCode,
            String accountName,
            int yearVal) {
        Optional<MeasurePotentialPlan> plan = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId).stream()
                .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                        && ((accountName == null && p.getMeasureAccountName() == null)
                        || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                .findFirst();
        if (plan.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(plan.get().getId()).stream()
                .filter(d -> d.getYear() != null && d.getYear().equals(yearVal))
                .findFirst()
                .map(d -> d.getTotalAmount() != null ? d.getTotalAmount() : BigDecimal.ZERO)
                .orElse(BigDecimal.ZERO);
    }
}
