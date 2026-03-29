package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.potential.application.common.PotentialMonthlyTotalUtil;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanSaveCommand;
import com.lge.winx.biz.measure.potential.persistence.port.MeasurePotentialPlanCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mass Upload — IL1·IL2 <b>Plan</b> 패스 전용. 시트 (Plan) 금액을 {@code measure_potential_plan} /
 * {@code measure_potential_plan_detail} 에 반영한다. (실행 축 {@code measure_potential} 은
 * {@link MassUploadPotentialExecutionPersistService} 가 담당.)
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadMeasurePotentialPlanPersistService {

    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialPlanCommandPort measurePotentialPlanCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    public void savePlanPotentialsForMassUpload(SavePotentialExecutionRequest request) {
        Long nodeMeasureId = request.getNodeMeasureId();
        String userId = ContextInfoUtil.getContextMemberNoToString();
        int potentialSize = request.getPotentials() != null ? request.getPotentials().size() : 0;
        log.info("[MassUpload] save plan potentials | requesterId={} nodeMeasureId={} potentialSize={}",
                userId, nodeMeasureId, potentialSize);

        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));

        String levelCode = measure.getMeasureLevelCode();
        if (!MeasureLevelCode.IL1.getCode().equals(levelCode) && !MeasureLevelCode.IL2.getCode().equals(levelCode)) {
            throw new CustomApiException(BaseErrorCode.MEASURE_LEVEL_INVALID,
                    "Mass Upload Plan Potential은 IL1·IL2 Measure만 가능합니다. currentLevel=" + levelCode);
        }

        measure.setCurrencyCode(MassUploadCurrencyResolver.coalesceMeasureCurrency(request.getCurrency(), measure.getCurrencyCode()));
        validateMeasureAccountCodes(request.getPotentials());

        Map<Long, MeasurePotentialPlan> planMap = measurePotentialPlanQueryPort
                .findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .collect(Collectors.toMap(MeasurePotentialPlan::getId, p -> p));

        for (SavePotentialExecutionItemRequest item : request.getPotentials()) {
            if (item.getId() == null) {
                createPlanPotential(measure, item, userId);
            } else {
                MeasurePotentialPlan plan = getValidPlan(planMap, item.getId());
                processPlanPotential(plan, item, userId);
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

    private void createPlanPotential(NodeMeasure measure, SavePotentialExecutionItemRequest item, String userId) {
        PotentialPlanSaveCommand planCmd = new PotentialPlanSaveCommand();
        planCmd.setAccountCode(item.getMeasureAccountCode());
        planCmd.setAccountName(item.getMeasureAccountName());
        PotentialPlanDetailSaveCommand detailCmd = toDetailCommand(item);
        measurePotentialPlanCommandPort.insertPlanWithDetails(measure.getId(), planCmd, List.of(detailCmd), userId);
        log.debug("[MassUpload] plan potential created | measureId={} account={}", measure.getId(), item.getMeasureAccountCode());
    }

    private void processPlanPotential(MeasurePotentialPlan plan, SavePotentialExecutionItemRequest item, String userId) {

        List<MeasurePotentialPlanDetail> originalDetails = measurePotentialPlanDetailQueryPort
                .findByMeasurePotentialPlanId(plan.getId());
        MeasurePotentialPlanDetail originalDetail = originalDetails.stream()
                .filter(d -> d.getYear() != null && item.getYear() != null && d.getYear().equals(item.getYear()))
                .findFirst()
                .orElse(null);

        if (originalDetail == null) {
            createDetailForExistingPlan(plan, item, userId);
            return;
        }

        applyPlanDetailUpdateAndSave(originalDetail, item, userId);
        log.debug("[MassUpload] plan potential detail update | planId={} measureId={}", plan.getId(), plan.getNodeMeasureId());
    }

    private void createDetailForExistingPlan(MeasurePotentialPlan plan, SavePotentialExecutionItemRequest item, String userId) {

        PotentialPlanDetailSaveCommand detailCmd = toDetailCommand(item);
        measurePotentialPlanCommandPort.insertDetail(plan.getId(), detailCmd, userId);
    }

    private MeasurePotentialPlan getValidPlan(Map<Long, MeasurePotentialPlan> map, Long id) {
        MeasurePotentialPlan plan = map.get(id);
        if (plan == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        return plan;
    }

    private void applyPlanDetailUpdateAndSave(
            MeasurePotentialPlanDetail orig,
            SavePotentialExecutionItemRequest req,
            String userId) {

        PotentialPlanDetailSaveCommand cmd = toDetailCommand(req);
        measurePotentialPlanCommandPort.updateDetail(orig.getId(), cmd, userId);
    }

    private static PotentialPlanDetailSaveCommand toDetailCommand(SavePotentialExecutionItemRequest item) {
        PotentialPlanDetailSaveCommand cmd = new PotentialPlanDetailSaveCommand();
        cmd.setPotentialPlanDetailId(item.getDetailId());
        cmd.setYear(item.getYear());
        cmd.setAmountJan(item.getAmountJan());
        cmd.setAmountFeb(item.getAmountFeb());
        cmd.setAmountMar(item.getAmountMar());
        cmd.setAmountApr(item.getAmountApr());
        cmd.setAmountMay(item.getAmountMay());
        cmd.setAmountJun(item.getAmountJun());
        cmd.setAmountJul(item.getAmountJul());
        cmd.setAmountAug(item.getAmountAug());
        cmd.setAmountSep(item.getAmountSep());
        cmd.setAmountOct(item.getAmountOct());
        cmd.setAmountNov(item.getAmountNov());
        cmd.setAmountDec(item.getAmountDec());
        cmd.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(cmd));
        return cmd;
    }
}
