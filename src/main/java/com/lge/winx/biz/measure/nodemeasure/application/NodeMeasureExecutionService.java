package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ApprovalHistoryDto;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionMonthlyAmountResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationRowResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionTaskResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureExecutionUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.*;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureExecutionService implements NodeMeasureExecutionUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public ExecutionSectionResponse getExecution(Long id, String lang) {
        NodeMeasure nodeMeasure = nodeMeasureQueryPort.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                nodeMeasure.getNodeBusinessId(), nodeMeasure.getId());

        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(id);
        List<Long> allPotentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        List<MeasurePotentialDetail> potentialDetails = allPotentialIds.isEmpty()
                ? Collections.emptyList()
                : measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(allPotentialIds);

        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(id);
        List<Long> planIds = plans.stream()
                .filter(p -> !MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES
                        .contains(p.getMeasureAccountCode()))
                .map(MeasurePotentialPlan::getId)
                .toList();
        List<MeasurePotentialPlanDetail> planDetails = planIds.isEmpty()
                ? Collections.emptyList()
                : measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(planIds);

        ExecutionSectionResponse response = new ExecutionSectionResponse();
        response.setTasks(toTaskResponses(id));
        response.setFinancialEffects(toFinancialEffects(potentials, potentialDetails, lang));
        response.setApprovalHistories(measureApprovalHistoryQueryUseCase
                // IL2 의 승인 히스토리만 추출한다.
                .getApprovalHistoryByMeasureAndLevel(id, MeasureLevelCode.IL2.getCode(), lang)
                .stream()
                .map(ApprovalHistoryDto::from)
                .toList());
        response.setCurrency(nodeMeasure.getCurrencyCode());
        OperationIncomeResult result = calculateOperationIncomeAndGap(potentials, potentialDetails, planDetails);
        response.setOperationIncome(result.operationIncome());
        response.setGap(result.gap());
        return response;
    }

    private List<ExecutionSectionTaskResponse> toTaskResponses(Long nodeMeasureId) {
        List<MeasureTask> tasks = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        if (tasks == null || tasks.isEmpty()) {
            return Collections.emptyList();
        }
        return tasks.stream()
                .map(this::toTaskResponse)
                .toList();
    }

    private ExecutionSectionTaskResponse toTaskResponse(MeasureTask task) {
        ExecutionSectionTaskResponse response = new ExecutionSectionTaskResponse();
        response.setId(task.getId());
        response.setMeasureId(task.getNodeMeasureId());
        response.setTrackingId(String.valueOf(task.getTrackingId()));
        response.setActionPlan(task.getAction());
        response.setStatusCode(task.getTaskStatusCode());
        response.setStatusName(ComTaskStatusCode.fromCode(task.getTaskStatusCode()).getName());
        response.setIssuesRemark(task.getRemarks());
        response.setPlanStartDate(task.getPlanStartDate());
        response.setPlanEndDate(task.getPlanEndDate());
        response.setActFcStartDate(task.getStartDate());
        response.setActFcEndDate(task.getEndDate());
        response.setDiffEndDay(task.getDiffEndDay());
        return response;
    }

    private List<RealizationRowResponse> toFinancialEffects(
            List<MeasurePotential> potentials, List<MeasurePotentialDetail> potentialDetails, String lang) {
        if (potentials == null || potentials.isEmpty()) {
            return Collections.emptyList();
        }

        Set<String> accountCodes = potentials.stream()
                .map(MeasurePotential::getMeasureAccountCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> accountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(accountCodes);

        Set<String> parentCodes = accountMap.values().stream()
                .map(MeasureAccount::getParentCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> parentAccountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(parentCodes);

        Map<Long, List<MeasurePotentialDetail>> detailsByPotentialId = potentialDetails.stream()
                .collect(Collectors.groupingBy(MeasurePotentialDetail::getMeasurePotentialId));
        List<RealizationRowResponse> results = new ArrayList<>();
        for (MeasurePotential potential : potentials) {
            List<MeasurePotentialDetail> details =
                    detailsByPotentialId.getOrDefault(potential.getId(), Collections.emptyList());
            MeasureAccount account = accountMap.get(potential.getMeasureAccountCode());
            MeasureAccount parentAccount = (account != null && account.getParentCode() != null)
                    ? parentAccountMap.get(account.getParentCode())
                    : null;
            for (MeasurePotentialDetail detail : details) {
                results.add(toFinancialEffect(potential, detail, account, parentAccount, lang));
            }
        }
        return results;
    }

    private OperationIncomeResult calculateOperationIncomeAndGap(
            List<MeasurePotential> potentials, List<MeasurePotentialDetail> allPotentialDetails,
            List<MeasurePotentialPlanDetail> planDetails) {
        Set<Long> includedPotentialIds = potentials.stream()
                .filter(p -> !MeasureAccountExcludedFromManagement.OPERATING_INCOME_EXCLUDED_CODES
                        .contains(p.getMeasureAccountCode()))
                .map(MeasurePotential::getId)
                .collect(Collectors.toSet());
        List<MeasurePotentialDetail> filteredPotentialDetails = allPotentialDetails.stream()
                .filter(d -> includedPotentialIds.contains(d.getMeasurePotentialId()))
                .toList();

        Map<Integer, BigDecimal[]> potentialByYear = sumByYear(filteredPotentialDetails);
        Map<Integer, BigDecimal[]> planByYear = sumPlanByYear(planDetails);

        List<ExecutionMonthlyAmountResponse> operationIncome = toMonthlyList(potentialByYear);
        List<ExecutionMonthlyAmountResponse> gap = calculateGapByYear(planByYear, potentialByYear);

        return new OperationIncomeResult(operationIncome, gap);
    }

    private Map<Integer, BigDecimal[]> sumByYear(List<MeasurePotentialDetail> details) {
        Map<Integer, BigDecimal[]> map = new LinkedHashMap<>();
        for (MeasurePotentialDetail d : details) {
            if (d.getYear() == null) continue;
            BigDecimal[] m = map.computeIfAbsent(d.getYear(), y -> newZeroArray());
            addToArray(m, d.getAmountJan(), d.getAmountFeb(), d.getAmountMar(), d.getAmountApr(),
                    d.getAmountMay(), d.getAmountJun(), d.getAmountJul(), d.getAmountAug(),
                    d.getAmountSep(), d.getAmountOct(), d.getAmountNov(), d.getAmountDec());
        }
        return map;
    }

    private Map<Integer, BigDecimal[]> sumPlanByYear(List<MeasurePotentialPlanDetail> details) {
        Map<Integer, BigDecimal[]> map = new LinkedHashMap<>();
        for (MeasurePotentialPlanDetail d : details) {
            if (d.getYear() == null) continue;
            BigDecimal[] m = map.computeIfAbsent(d.getYear(), y -> newZeroArray());
            addToArray(m, d.getAmountJan(), d.getAmountFeb(), d.getAmountMar(), d.getAmountApr(),
                    d.getAmountMay(), d.getAmountJun(), d.getAmountJul(), d.getAmountAug(),
                    d.getAmountSep(), d.getAmountOct(), d.getAmountNov(), d.getAmountDec());
        }
        return map;
    }

    private List<ExecutionMonthlyAmountResponse> toMonthlyList(Map<Integer, BigDecimal[]> byYear) {
        List<ExecutionMonthlyAmountResponse> list = new ArrayList<>();
        byYear.forEach((year, m) -> list.add(toResponse(year, m)));
        return list;
    }

    private List<ExecutionMonthlyAmountResponse> calculateGapByYear(
            Map<Integer, BigDecimal[]> planByYear, Map<Integer, BigDecimal[]> potentialByYear) {
        Map<Integer, BigDecimal[]> gapMap = new LinkedHashMap<>();
        potentialByYear.forEach((year, m) -> gapMap.put(year, m.clone()));
        planByYear.forEach((year, planM) -> {
            BigDecimal[] gapM = gapMap.computeIfAbsent(year, y -> newZeroArray());
            for (int i = 0; i < 12; i++) {
                gapM[i] = gapM[i].subtract(planM[i]);
            }
        });
        return toMonthlyList(gapMap);
    }

    private ExecutionMonthlyAmountResponse toResponse(Integer year, BigDecimal[] m) {
        ExecutionMonthlyAmountResponse r = new ExecutionMonthlyAmountResponse();
        r.setYear(year);
        r.setJan(m[0]); r.setFeb(m[1]); r.setMar(m[2]); r.setApr(m[3]);
        r.setMay(m[4]); r.setJun(m[5]); r.setJul(m[6]); r.setAug(m[7]);
        r.setSep(m[8]); r.setOct(m[9]); r.setNov(m[10]); r.setDec(m[11]);
        return r;
    }

    private BigDecimal[] newZeroArray() {
        BigDecimal[] m = new BigDecimal[12];
        for (int i = 0; i < 12; i++) m[i] = BigDecimal.ZERO;
        return m;
    }

    private void addToArray(BigDecimal[] m, BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr,
            BigDecimal may, BigDecimal jun, BigDecimal jul, BigDecimal aug,
            BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {
        m[0] = m[0].add(nullToZero(jan)); m[1] = m[1].add(nullToZero(feb));
        m[2] = m[2].add(nullToZero(mar)); m[3] = m[3].add(nullToZero(apr));
        m[4] = m[4].add(nullToZero(may)); m[5] = m[5].add(nullToZero(jun));
        m[6] = m[6].add(nullToZero(jul)); m[7] = m[7].add(nullToZero(aug));
        m[8] = m[8].add(nullToZero(sep)); m[9] = m[9].add(nullToZero(oct));
        m[10] = m[10].add(nullToZero(nov)); m[11] = m[11].add(nullToZero(dec));
    }

    private record OperationIncomeResult(List<ExecutionMonthlyAmountResponse> operationIncome,
                                         List<ExecutionMonthlyAmountResponse> gap) {}

    private BigDecimal nullToZero(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private RealizationRowResponse toFinancialEffect(
            MeasurePotential potential,
            MeasurePotentialDetail detail,
            MeasureAccount account,
            MeasureAccount parentAccount,
            String lang
    ) {
        RealizationRowResponse response = new RealizationRowResponse();
        response.setId(potential.getId());
        response.setDetailId(detail.getId());
        response.setMeasureId(potential.getNodeMeasureId());
        response.setTrackingId(String.valueOf(potential.getTrackingId()));
        response.setAccountCode(potential.getMeasureAccountCode());
        response.setAccountName(potential.getMeasureAccountName());
        if (account != null) {
            response.setAccountCodeName(resolveName(account.getName(), account.getNameEn(), lang));
        }
        if (parentAccount != null) {
            response.setParentAccountCode(parentAccount.getCode());
            response.setParentAccountCodeName(resolveName(parentAccount.getName(), parentAccount.getNameEn(), lang));
        }
        response.setYear(detail.getYear());
        response.setJan(detail.getAmountJan());
        response.setFeb(detail.getAmountFeb());
        response.setMar(detail.getAmountMar());
        response.setApr(detail.getAmountApr());
        response.setMay(detail.getAmountMay());
        response.setJun(detail.getAmountJun());
        response.setJul(detail.getAmountJul());
        response.setAug(detail.getAmountAug());
        response.setSep(detail.getAmountSep());
        response.setOct(detail.getAmountOct());
        response.setNov(detail.getAmountNov());
        response.setDec(detail.getAmountDec());
        return response;
    }

    private String resolveName(String name, String nameEn, String lang) {
        if ("en".equalsIgnoreCase(lang) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name;
    }
}
