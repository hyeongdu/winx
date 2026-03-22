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

        List<MeasurePotential> existingPotentials = amountMode == PotentialSheetAmountMode.IMPLEMENTATION_ONLY
                ? new ArrayList<>(measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                : new ArrayList<>();
        List<MeasurePotentialPlan> existingPlans = amountMode == PotentialSheetAmountMode.PLAN_ONLY
                ? new ArrayList<>(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId))
                : new ArrayList<>();

        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            String accountLarge = MassUploadApplyCellSupport.cellPotential(row, MassUploadHeader.ACCOUNT_LARGE);
            String account2 = MassUploadApplyCellSupport.cellPotential(row, MassUploadHeader.ACCOUNT2);
            final String accountCode;
            final String accountName;
            if (MassUploadPotentialAccountRules.isOthersKpisAccountLarge(accountLarge)) {
                if (account2 == null || account2.isBlank()) {
                    continue;
                }
                accountCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
                accountName = account2.trim();
            } else {
                MeasureAccount account = account2 != null && !account2.isBlank()
                        ? accountByNameEn.get(account2.trim().toLowerCase())
                        : null;
                if (account != null && account.getCode() != null && !account.getCode().isBlank()) {
                    String code = account.getCode().trim();
                    if (MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode().equals(code)
                            || MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode().equals(code)) {
                        accountCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
                        accountName = account2.trim();
                    } else {
                        accountCode = code;
                        accountName = null;
                    }
                } else {
                    accountCode = null;
                    accountName = null;
                }
            }
            if (accountCode == null) {
                continue;
            }

            Optional<MeasurePotential> potentialOpt = amountMode == PotentialSheetAmountMode.IMPLEMENTATION_ONLY
                    ? existingPotentials.stream()
                    .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                            && ((accountName == null && p.getMeasureAccountName() == null)
                            || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                    .findFirst()
                    : Optional.empty();
            List<MeasurePotentialDetail> existingDetails = potentialOpt
                    .map(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()))
                    .orElse(List.of());

            Optional<MeasurePotentialPlan> planOpt = amountMode == PotentialSheetAmountMode.PLAN_ONLY
                    ? existingPlans.stream()
                    .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                            && ((accountName == null && p.getMeasureAccountName() == null)
                            || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                    .findFirst()
                    : Optional.empty();
            List<MeasurePotentialPlanDetail> existingPlanDetails = planOpt
                    .map(p -> measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(p.getId()))
                    .orElse(List.of());

            BigDecimal amountMultiplier = MassUploadCurrencyResolver.getPotentialAmountMultiplier(
                    MassUploadCurrencyResolver.coalesceMeasureCurrency(measure.getCurrencyCode()));

            for (int year = startYear; year <= endYear; year++) {
                final int yearVal = year;
                BigDecimal totalAmount;
                if (amountMode == PotentialSheetAmountMode.PLAN_ONLY) {
                    BigDecimal planPart = row.getCells() == null
                            ? null
                            : MassUploadApplyCellSupport.sumYearAmountFromCells(row.getCells(), year, true);
                    if (planPart == null) {
                        planPart = BigDecimal.ZERO;
                    }
                    totalAmount = planPart.multiply(amountMultiplier);
                } else {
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
                    totalAmount = base.add(execRaw.multiply(amountMultiplier));
                }
                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setMeasureAccountCode(accountCode);
                item.setMeasureAccountName(accountName);
                item.setYear(yearVal);
                item.setTotalAmount(totalAmount);
                if (amountMode == PotentialSheetAmountMode.PLAN_ONLY) {
                    if (planOpt.isPresent()) {
                        item.setId(planOpt.get().getId());
                        existingPlanDetails.stream()
                                .filter(d -> d.getYear() != null && d.getYear().equals(yearVal))
                                .findFirst()
                                .ifPresent(d -> item.setDetailId(d.getId()));
                    } else {
                        item.setId(null);
                    }
                } else {
                    if (potentialOpt.isPresent()) {
                        item.setId(potentialOpt.get().getId());
                        existingDetails.stream()
                                .filter(d -> d.getYear() != null && d.getYear().equals(yearVal))
                                .findFirst()
                                .ifPresent(d -> item.setDetailId(d.getId()));
                    } else {
                        item.setId(null);
                    }
                }
                if (amountMode == PotentialSheetAmountMode.PLAN_ONLY) {
                    MassUploadApplyCellSupport.applyPlanMonthAmountsScaled(
                            item, row.getCells(), yearVal, amountMultiplier);
                } else {
                    MassUploadApplyCellSupport.applyExecutionMonthAmountsScaled(
                            item, row.getCells(), yearVal, amountMultiplier);
                }

                SavePotentialExecutionRequest req = new SavePotentialExecutionRequest();
                req.setNodeMeasureId(nodeMeasureId);
                req.setPotentials(List.of(item));
                log.debug("[MassUpload] saving potential | trackingId={} nodeMeasureId={} accountCode={} year={} amountMode={}",
                        trackingId, nodeMeasureId, accountCode, yearVal, amountMode);
                if (amountMode == PotentialSheetAmountMode.PLAN_ONLY) {
                    massUploadMeasurePotentialPlanPersistService.savePlanPotentialsForMassUpload(req);
                    if (planOpt.isEmpty()) {
                        Optional<MeasurePotentialPlan> created = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId).stream()
                                .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                                        && ((accountName == null && p.getMeasureAccountName() == null)
                                        || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                                .filter(p -> measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(p.getId()).stream()
                                        .anyMatch(d -> d.getYear() != null && d.getYear().equals(yearVal)))
                                .findFirst();
                        if (created.isPresent()) {
                            planOpt = created;
                            existingPlans.add(created.get());
                            existingPlanDetails = measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(created.get().getId());
                        }
                    }
                } else {
                    massUploadPotentialExecutionPersistService.savePotentialsForMassUpload(req);
                    if (potentialOpt.isEmpty()) {
                        Optional<MeasurePotential> created = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId).stream()
                                .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                                        && ((accountName == null && p.getMeasureAccountName() == null)
                                        || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                                .filter(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()).stream()
                                        .anyMatch(d -> d.getYear() != null && d.getYear().equals(yearVal)))
                                .findFirst();
                        if (created.isPresent()) {
                            potentialOpt = created;
                            existingPotentials.add(created.get());
                            existingDetails = measurePotentialDetailQueryPort.findByMeasurePotentialId(created.get().getId());
                        }
                    }
                }
            }
        }
        log.debug("[MassUpload] potentials saved trackingId={} rows={} amountMode={}", trackingId, dto.getPotentialRows().size(), amountMode);
    }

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
