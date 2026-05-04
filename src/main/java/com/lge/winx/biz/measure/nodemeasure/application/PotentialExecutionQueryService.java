package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.biz.freezing.persistence.port.FreezingPotentialQueryPort;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionMonthlyAmountResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionDetailItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.domain.PotentialEditablePolicy;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PotentialExecutionQueryService implements PotentialExecutionQueryUseCase {

    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final FreezingPotentialQueryPort freezingPotentialQueryPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public PotentialExecutionSectionResponse getPotentials(Long nodeMeasureId, String lang) {
        NodeMeasure nodeMeasure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "NodeMeasure not found: " + nodeMeasureId));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                nodeMeasure.getNodeBusinessId(), nodeMeasure.getId());

        FreezingPotential freezing = freezingPotentialQueryPort
                .findActiveByBusinessId(nodeMeasure.getNodeBusinessId())
                .orElse(null);

        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);

        Set<String> accountCodes = Stream.concat(
                plans.stream().map(MeasurePotentialPlan::getMeasureAccountCode),
                potentials.stream().map(MeasurePotential::getMeasureAccountCode)
        ).filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, MeasureAccount> accountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(accountCodes);

        Set<String> parentCodes = accountMap.values().stream()
                .map(MeasureAccount::getParentCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> parentAccountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(parentCodes);

        List<PotentialExecutionItemResponse> planList = plans.stream()
                .map(plan -> toResponseFromPlan(plan, accountMap, parentAccountMap, lang))
                .toList();

        List<PotentialExecutionItemResponse> executionList = potentials.stream()
                .map(potential -> toResponse(potential, freezing, accountMap, parentAccountMap, lang))
                .toList();

        return PotentialExecutionSectionResponse.builder()
                .currency(nodeMeasure.getCurrencyCode())
                .planList(planList)
                .executionList(executionList)
                .operatingIncomePlan(computeOperatingIncome(planList))
                .operatingIncomeActfc(computeOperatingIncome(executionList))
                .build();
    }

    /**
     * AC0051(영업외이익), AC0052(기타KPIs) 제외하고 연도별 월별 금액을 합산한다.
     */
    private List<ExecutionMonthlyAmountResponse> computeOperatingIncome(
            List<PotentialExecutionItemResponse> items) {
        Map<Integer, ExecutionMonthlyAmountResponse> byYear = new LinkedHashMap<>();
        for (PotentialExecutionItemResponse item : items) {
            if (MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES
                    .contains(item.getMeasureAccountCode())) {
                continue;
            }
            for (PotentialExecutionDetailItemResponse detail : item.getDetails()) {
                ExecutionMonthlyAmountResponse row = byYear.computeIfAbsent(
                        detail.getYear(), this::newZeroRow);
                addDetail(row, detail);
            }
        }
        return new ArrayList<>(byYear.values());
    }

    private ExecutionMonthlyAmountResponse newZeroRow(Integer year) {
        ExecutionMonthlyAmountResponse r = new ExecutionMonthlyAmountResponse();
        r.setYear(year);
        r.setJan(BigDecimal.ZERO); r.setFeb(BigDecimal.ZERO); r.setMar(BigDecimal.ZERO);
        r.setApr(BigDecimal.ZERO); r.setMay(BigDecimal.ZERO); r.setJun(BigDecimal.ZERO);
        r.setJul(BigDecimal.ZERO); r.setAug(BigDecimal.ZERO); r.setSep(BigDecimal.ZERO);
        r.setOct(BigDecimal.ZERO); r.setNov(BigDecimal.ZERO); r.setDec(BigDecimal.ZERO);
        return r;
    }

    private void addDetail(ExecutionMonthlyAmountResponse row, PotentialExecutionDetailItemResponse detail) {
        row.setJan(add(row.getJan(), detail.getAmountJan()));
        row.setFeb(add(row.getFeb(), detail.getAmountFeb()));
        row.setMar(add(row.getMar(), detail.getAmountMar()));
        row.setApr(add(row.getApr(), detail.getAmountApr()));
        row.setMay(add(row.getMay(), detail.getAmountMay()));
        row.setJun(add(row.getJun(), detail.getAmountJun()));
        row.setJul(add(row.getJul(), detail.getAmountJul()));
        row.setAug(add(row.getAug(), detail.getAmountAug()));
        row.setSep(add(row.getSep(), detail.getAmountSep()));
        row.setOct(add(row.getOct(), detail.getAmountOct()));
        row.setNov(add(row.getNov(), detail.getAmountNov()));
        row.setDec(add(row.getDec(), detail.getAmountDec()));
    }

    private BigDecimal add(BigDecimal a, BigDecimal b) {
        return (a == null ? BigDecimal.ZERO : a).add(b == null ? BigDecimal.ZERO : b);
    }

    private PotentialExecutionItemResponse toResponseFromPlan(
            MeasurePotentialPlan plan,
            Map<String, MeasureAccount> accountMap,
            Map<String, MeasureAccount> parentAccountMap,
            String lang
    ) {
        MeasureAccount account = accountMap.get(plan.getMeasureAccountCode());
        MeasureAccount parentAccount = (account != null && account.getParentCode() != null)
                ? parentAccountMap.get(account.getParentCode())
                : null;

        List<MeasurePotentialPlanDetail> detailList = measurePotentialPlanDetailQueryPort
                .findByMeasurePotentialPlanId(plan.getId());

        List<PotentialExecutionDetailItemResponse> detailResponses = detailList.stream()
                .map(d -> PotentialExecutionDetailItemResponse.builder()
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
                        .isEditableJan(false)
                        .isEditableFeb(false)
                        .isEditableMar(false)
                        .isEditableApr(false)
                        .isEditableMay(false)
                        .isEditableJun(false)
                        .isEditableJul(false)
                        .isEditableAug(false)
                        .isEditableSep(false)
                        .isEditableOct(false)
                        .isEditableNov(false)
                        .isEditableDec(false)
                        .isEditableTotalAmount(false)
                        .build())
                .toList();

        return PotentialExecutionItemResponse.builder()
                .id(plan.getId())
                .measureAccountCode(plan.getMeasureAccountCode())
                .measureAccountName(plan.getMeasureAccountName())
                .measureAccountCodeName(account != null ? resolveName(account.getName(), account.getNameEn(), lang) : null)
                .parentAccountCode(parentAccount != null ? parentAccount.getCode() : null)
                .parentAccountCodeName(parentAccount != null ? resolveName(parentAccount.getName(), parentAccount.getNameEn(), lang) : null)
                .trackingId(plan.getTrackingId())
                .details(detailResponses)
                .build();
    }

    private PotentialExecutionItemResponse toResponse(
            MeasurePotential potential,
            FreezingPotential freezing,
            Map<String, MeasureAccount> accountMap,
            Map<String, MeasureAccount> parentAccountMap,
            String lang
    ) {
        MeasureAccount account = accountMap.get(potential.getMeasureAccountCode());
        MeasureAccount parentAccount = (account != null && account.getParentCode() != null)
                ? parentAccountMap.get(account.getParentCode())
                : null;

        List<MeasurePotentialDetail> detailList = measurePotentialDetailQueryPort
                .findByMeasurePotentialId(potential.getId());

        List<PotentialExecutionDetailItemResponse> detailResponses = detailList.stream()
                .map(d -> PotentialExecutionDetailItemResponse.builder()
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
                        .isEditableJan(PotentialEditablePolicy.isEditable(d.getYear(), 1, freezing))
                        .isEditableFeb(PotentialEditablePolicy.isEditable(d.getYear(), 2, freezing))
                        .isEditableMar(PotentialEditablePolicy.isEditable(d.getYear(), 3, freezing))
                        .isEditableApr(PotentialEditablePolicy.isEditable(d.getYear(), 4, freezing))
                        .isEditableMay(PotentialEditablePolicy.isEditable(d.getYear(), 5, freezing))
                        .isEditableJun(PotentialEditablePolicy.isEditable(d.getYear(), 6, freezing))
                        .isEditableJul(PotentialEditablePolicy.isEditable(d.getYear(), 7, freezing))
                        .isEditableAug(PotentialEditablePolicy.isEditable(d.getYear(), 8, freezing))
                        .isEditableSep(PotentialEditablePolicy.isEditable(d.getYear(), 9, freezing))
                        .isEditableOct(PotentialEditablePolicy.isEditable(d.getYear(), 10, freezing))
                        .isEditableNov(PotentialEditablePolicy.isEditable(d.getYear(), 11, freezing))
                        .isEditableDec(PotentialEditablePolicy.isEditable(d.getYear(), 12, freezing))
                        .isEditableTotalAmount(false)
                        .build())
                .toList();

        return PotentialExecutionItemResponse.builder()
                .id(potential.getId())
                .measureAccountCode(potential.getMeasureAccountCode())
                .measureAccountName(potential.getMeasureAccountName())
                .measureAccountCodeName(account != null ? resolveName(account.getName(), account.getNameEn(), lang) : null)
                .parentAccountCode(parentAccount != null ? parentAccount.getCode() : null)
                .parentAccountCodeName(parentAccount != null ? resolveName(parentAccount.getName(), parentAccount.getNameEn(), lang) : null)
                .trackingId(potential.getTrackingId())
                .details(detailResponses)
                .build();
    }

    private String resolveName(String name, String nameEn, String lang) {
        if ("en".equalsIgnoreCase(lang) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name;
    }
}
