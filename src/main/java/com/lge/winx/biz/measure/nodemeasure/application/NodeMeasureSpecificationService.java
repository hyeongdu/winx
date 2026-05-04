package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ApprovalHistoryDto;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationFinancialEffectResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationMeasureResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationTaskResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.UserRefResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationUseCase;
import com.lge.winx.common.enums.ComTaskStatusCode;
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
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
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
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public SpecificationSectionResponse getSpecification(Long id, String lang) {
        NodeMeasure measure = loadMeasure(id);
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());

        SpecificationMeasureResponse measureResponse = toSpecificationMeasureResponse(measure, lang);

        SpecificationSectionResponse response = new SpecificationSectionResponse();
        response.setId(measureResponse.getId());
        response.setTrackingId(measureResponse.getTrackingId());
        response.setModuleLeader(measureResponse.getModuleLeader());
        response.setMeasureFrequency(measureResponse.getMeasureFrequency());
        response.setMeasureCustomized(measureResponse.getMeasureCustomized());
        response.setDescription(measureResponse.getDescription());
        response.setModuleController(measureResponse.getModuleController());
        response.setMeasureAccount(measureResponse.getMeasureAccount());
        response.setAssumptionOfMeasure(measureResponse.getAssumptionOfMeasure());
        response.setTasks(toTaskResponses(measure.getId()));
        response.setFinancialEffects(toFinancialEffects(measure.getId(), lang));
        response.setCurrency(measure.getCurrencyCode());
        response.setApprovalHistories(
                measureApprovalHistoryQueryUseCase
                        .getApprovalHistoryByMeasureAndLevel(measure.getId(), MeasureLevelCode.IL1.getCode(), lang)
                        .stream()
                        .map(ApprovalHistoryDto::from)
                        .toList()
        );
        return response;
    }

    private SpecificationMeasureResponse toSpecificationMeasureResponse(NodeMeasure measure, String lang) {
        var userIds = Stream.of(measure.getModuleLeaderId(), measure.getModuleControllerId())
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> userNameMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        SpecificationMeasureResponse response = new SpecificationMeasureResponse();
        response.setId(measure.getId());
        response.setTrackingId(measure.getTrackingId());
        response.setModuleLeader(toUserRef(measure.getModuleLeaderId(), userNameMap));
        response.setMeasureFrequency(resolveMeasureFrequency(measure.getMeasureFrequencyCode(), lang));
        response.setMeasureCustomized(resolveMeasureCustomized(measure.getMeasureCustomizedCode(), lang));
        response.setDescription(measure.getDescription());
        response.setModuleController(toUserRef(measure.getModuleControllerId(), userNameMap));
        response.setMeasureAccount(resolveMeasureAccount(measure.getMeasureAccountCode(), lang));
        response.setAssumptionOfMeasure(measure.getAssumptionOfMeasure());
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
        response.setStatusCode(task.getTaskStatusCode());
        response.setIssuesRemark(task.getRemarks());
        response.setStartDate(task.getStartDate());
        response.setEndDate(task.getEndDate());
        return response;
    }

    private List<SpecificationFinancialEffectResponse> toFinancialEffects(Long nodeMeasureId, String lang) {
        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findByNodeMeasureId(nodeMeasureId);
        if (plans == null || plans.isEmpty()) {
            return Collections.emptyList();
        }

        Set<String> accountCodes = plans.stream()
                .map(MeasurePotentialPlan::getMeasureAccountCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> accountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(accountCodes);

        Set<String> parentCodes = accountMap.values().stream()
                .map(MeasureAccount::getParentCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> parentAccountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(parentCodes);

        List<SpecificationFinancialEffectResponse> results = new ArrayList<>();
        for (MeasurePotentialPlan plan : plans) {
            List<MeasurePotentialPlanDetail> details = measurePotentialPlanDetailQueryPort
                    .findByMeasurePotentialPlanId(plan.getId());
            if (details == null || details.isEmpty()) {
                continue;
            }
            MeasureAccount account = accountMap.get(plan.getMeasureAccountCode());
            MeasureAccount parentAccount = (account != null && account.getParentCode() != null)
                    ? parentAccountMap.get(account.getParentCode())
                    : null;
            for (MeasurePotentialPlanDetail detail : details) {
                results.add(toFinancialEffect(plan, detail, account, parentAccount, lang));
            }
        }
        return results;
    }

    private SpecificationFinancialEffectResponse toFinancialEffect(
            MeasurePotentialPlan potential,
            MeasurePotentialPlanDetail detail,
            MeasureAccount account,
            MeasureAccount parentAccount,
            String lang
    ) {
        SpecificationFinancialEffectResponse response = new SpecificationFinancialEffectResponse();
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

    private UserRefResponse toUserRef(Long userId, Map<Long, String> userNameMap) {
        if (userId == null) {
            return null;
        }
        UserRefResponse ref = new UserRefResponse();
        ref.setId(userId);
        ref.setName(userNameMap.get(userId));
        return ref;
    }

    private ComCodeResponse resolveMeasureFrequency(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        Optional<MeasureFrequency> optional = lookUpCodeQueryPort.findMeasureFrequencyByCode(code);
        if (optional == null || optional.isEmpty()) {
            return ComCodeResponse.builder().code(code).name(null).build();
        }
        MeasureFrequency entity = optional.get();
        return ComCodeResponse.builder()
                .code(entity.getCode())
                .name(resolveName(entity.getName(), entity.getNameEn(), lang))
                .build();
    }

    private ComCodeResponse resolveMeasureCustomized(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        Optional<MeasureCustomized> optional = lookUpCodeQueryPort.findMeasureCustomizedByCode(code);
        if (optional == null || optional.isEmpty()) {
            return ComCodeResponse.builder().code(code).name(null).build();
        }
        MeasureCustomized entity = optional.get();
        return ComCodeResponse.builder()
                .code(entity.getCode())
                .name(entity.getName())
                .build();
    }

    private ComCodeResponse resolveMeasureAccount(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        Optional<MeasureAccount> optional = lookUpCodeQueryPort.findMeasureAccountByCode(code);
        if (optional == null || optional.isEmpty()) {
            return ComCodeResponse.builder().code(code).name(null).build();
        }
        MeasureAccount entity = optional.get();
        return ComCodeResponse.builder()
                .code(entity.getCode())
                .name(resolveName(entity.getName(), entity.getNameEn(), lang))
                .build();
    }

    private String resolveName(String name, String nameEn, String lang) {
        if ("en".equalsIgnoreCase(lang) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name;
    }
}
