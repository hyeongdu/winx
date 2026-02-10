package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ApprovalHistoryDto;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationFinancialEffectResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationTaskResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.UserRefResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationUseCase;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureSpecificationService implements NodeMeasureSpecificationUseCase {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final UserQueryPort userQueryPort;
    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;

    @Override
    public SpecificationSectionResponse getSpecification(Long id, String lang) {
        NodeMeasure measure = loadMeasure(id);

        SpecificationSectionResponse response = new SpecificationSectionResponse();
        response.setId(measure.getId());
        response.setTrackingId(measure.getTrackingId());
        response.setModuleLeader(resolveUser(measure.getModuleLeaderId()));
        response.setMeasureFrequency(resolveComCode(measure.getMeasureFrequencyCode()));
        response.setMeasureCustomized(resolveComCode(measure.getMeasureCustomizedCode()));
        response.setDescription(measure.getDescription());
        response.setModuleController(resolveUser(measure.getModuleControllerId()));
        response.setMeasureAccount(resolveComCode(measure.getMeasureAccountCode()));
        response.setAssumptionOfMeasure(measure.getAssumptionOfMeasure());
        response.setTasks(toTaskResponses(measure.getId()));
        response.setFinancialEffects(toFinancialEffects(measure.getId()));
        response.setApprovalHistories(
                measureApprovalHistoryQueryUseCase
                        .getApprovalHistoryByMeasureAndLevel(measure.getId(), MeasureLevelCode.IL1.getCode(), lang)
                        .stream()
                        .map(ApprovalHistoryDto::from)
                        .toList()
        );
        return response;
    }



    private NodeMeasure loadMeasure(Long id) {
        return nodeMeasureRepository.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));
    }

    private List<SpecificationTaskResponse> toTaskResponses(Long nodeMeasureId) {
        List<MeasureTaskPlan> tasks = measureTaskPlanQueryPort.findByNodeMeasureId(nodeMeasureId);
        if (tasks == null || tasks.isEmpty()) {
            return Collections.emptyList();
        }
        return tasks.stream()
                .map(this::toTaskResponse)
                .toList();
    }

    private SpecificationTaskResponse toTaskResponse(MeasureTaskPlan task) {
        SpecificationTaskResponse response = new SpecificationTaskResponse();
        response.setId(task.getId());
        response.setMeasureId(task.getNodeMeasureId());
        response.setTrackingId(String.valueOf(task.getTrackingId()));
        response.setActionPlan(task.getAction());
        response.setIssuesRemark(task.getRemarks());
        response.setStartDate(task.getStartDate());
        response.setEndDate(task.getEndDate());
        return response;
    }

    private List<SpecificationFinancialEffectResponse> toFinancialEffects(Long nodeMeasureId) {
        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findByNodeMeasureId(nodeMeasureId);
        if (plans == null || plans.isEmpty()) {
            return Collections.emptyList();
        }
        List<SpecificationFinancialEffectResponse> results = new ArrayList<>();
        for (MeasurePotentialPlan plan : plans) {
            List<MeasurePotentialPlanDetail> details = measurePotentialPlanDetailQueryPort
                    .findByMeasurePotentialPlanId(plan.getId());
            if (details == null || details.isEmpty()) {
                continue;
            }
            for (MeasurePotentialPlanDetail detail : details) {
                results.add(toFinancialEffect(plan, detail));
            }
        }
        return results;
    }

    private SpecificationFinancialEffectResponse toFinancialEffect(MeasurePotentialPlan potential, MeasurePotentialPlanDetail detail) {
        SpecificationFinancialEffectResponse response = new SpecificationFinancialEffectResponse();
        response.setId(potential.getId());
        response.setDetailId(detail.getId());
        response.setMeasureId(potential.getNodeMeasureId());
        response.setTrackingId(String.valueOf(potential.getTrackingId()));
        response.setAccountCode(potential.getMeasureAccountCode());
        response.setAccountName(potential.getMeasureAccountName());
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

    private ComCodeResponse resolveCost() {
        return ComCodeResponse.builder()
                .code("TODO")
                .name("TODO")
                .build();
    }

    private UserRefResponse resolveUser(Long userId) {
        if (userId == null) {
            return null;
        }
        Optional<User> user = userQueryPort.findById(userId);
        if (user.isEmpty()) {
            return null;
        }
        UserRefResponse ref = new UserRefResponse();
        ref.setId(user.get().getId());
        ref.setName(user.get().getName());
        return ref;
    }

    private ComCodeResponse resolveComCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        return ComCodeResponse.builder()
                .code(code)
                .name("TODO")
                .build();
    }
}
