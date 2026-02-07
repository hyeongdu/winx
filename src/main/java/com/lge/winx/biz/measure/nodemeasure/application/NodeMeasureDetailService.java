package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.application.port.LookUpCodeQueryUseCase;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalStatusQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureApprovalStatusResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureDetailResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeRefResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RegistrationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.UserRefResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureDetailUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NodeMeasureDetailService implements NodeMeasureDetailUseCase {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;
    private final UserQueryPort userQueryPort;
    private final LookUpCodeQueryUseCase lookUpCodeQueryUseCase;
    private final MeasureApprovalStatusQueryPort measureApprovalStatusQueryPort;
    private MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;

    @Override
    public NodeMeasureDetailResponse getMeasure(Long id, String lang) {
        log.info("Measure detail request: requesterId={}, measureId={}, lang={}",
                ContextInfoUtil.getContextMemberNoToString(), id, lang);

        NodeMeasure measure = loadMeasure(id);

        MeasureApprovalStatusResponse approvalStatus = toApprovalStatus(measure.getId(), measure.getMeasureLevelCode());
        RegistrationSectionResponse registration = toRegistrationSection(measure, lang);

        return NodeMeasureDetailResponse.builder()
                .approvalStatus(approvalStatus)
                .registration(registration)
                .build();
    }

    private NodeMeasure loadMeasure(Long id) {
        return nodeMeasureRepository.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));
    }

    private RegistrationSectionResponse toRegistrationSection(NodeMeasure measure, String lang) {
        RegistrationSectionResponse section = new RegistrationSectionResponse();

        section.setMeasureName(measure.getName());
        section.setMeasureType(resolveMeasureType(measure.getMeasureTypeCode(), lang));
        section.setStatus(resolveMeasureStatus(measure.getMeasureStatusCode()));
        section.setMeasureOwner(resolveMeasureOwner(measure.getMeasureOwnerId()));
        section.setPeriodStart(formatYearLabel(measure.getStartYear()));
        section.setPeriodEnd(formatYearLabel(measure.getEndYear()));
        section.setLegalEntity(resolveLegalEntity(measure.getMeasureLegalEntityCode(), lang));
        section.setCostCenter(resolveCostCenter(measure.getMeasureCostCenterCode(), lang));

        InitiativeContextDto context = findInitiativeContext(measure.getNodeInitiativeId());
        if (context != null) {
            section.setModule(toNodeRef(context.getModuleId(), context.getModuleName()));
            section.setWorkstream(toNodeRef(context.getWorkstreamId(), context.getWorkstreamName()));
            section.setProject(toNodeRef(context.getProjectId(), context.getProjectName()));
            section.setInitiative(toNodeRef(context.getInitiativeId(), context.getInitiativeName()));
        } else {
            log.warn("Initiative context not found: initiativeId={}", measure.getNodeInitiativeId());
            section.setInitiative(toNodeRef(measure.getNodeInitiativeId(), null));
        }

        section.setApprovalHistories(Collections.emptyList());
        return section;
    }

    private InitiativeContextDto findInitiativeContext(Long initiativeId) {
        return initiativeContextQueryPort.findContextByInitiativeId(initiativeId).orElse(null);
    }

    private ComCodeResponse resolveMeasureType(String code, String lang) {
        if (code == null || code.isBlank()) {
            return null;
        }
        List<LookupCodeResponse> candidates = lookUpCodeQueryUseCase.getMeasureType(lang);
        if (candidates == null) {
            return null;
        }
        return candidates.stream()
                .filter(item -> code.equals(item.getCode()))
                .findFirst()
                .map(item -> ComCodeResponse.builder()
                        .code(item.getCode())
                        .name(item.getName())
                        .build())
                .orElse(null);
    }

    private ComCodeResponse resolveMeasureStatus(String statusCode) {
        if (statusCode == null || statusCode.isBlank()) {
            return null;
        }
        ComMeasureStatusCode status = ComMeasureStatusCode.fromCode(statusCode);
        return ComCodeResponse.builder()
                .code(status.getCode())
                .name(status.getName())
                .build();
    }

    private UserRefResponse resolveMeasureOwner(Long ownerId) {
        if (ownerId == null) {
            return null;
        }
        Optional<User> optMeasureOwner = userQueryPort.findById(ownerId);

        if (optMeasureOwner.isEmpty()) {
            return null;
        }

        UserRefResponse ref = new UserRefResponse();
        ref.setId(optMeasureOwner.get().getId());
        ref.setName(optMeasureOwner.get().getName());
        return ref;

    }

    private ComCodeResponse resolveLegalEntity(String code, String lang) {
        return comCodeQueryUseCase.getLegalEntityByCode(code, lang);
    }

    private ComCodeResponse resolveCostCenter(String code, String lang) {
        return comCodeQueryUseCase.getCostCenterByCode(code, lang);
    }

    private String formatYearLabel(Integer year) {
        if (year == null) {
            return null;
        }
        return year + "년";
    }

    private NodeRefResponse toNodeRef(Long id, String name) {
        if (id == null && (name == null || name.isBlank())) {
            return null;
        }
        NodeRefResponse ref = new NodeRefResponse();
        ref.setId(id);
        ref.setName(name);
        return ref;
    }


    private MeasureApprovalStatusResponse toApprovalStatus(Long measureId, String measureLevelCode) {
        MeasureApprovalStatusResponse response = new MeasureApprovalStatusResponse();
        response.setNowMeasureLevelCode(measureLevelCode);

        measureApprovalStatusQueryPort
                .findCurrentRequestApprovalByMeasureIdAndFromLevel(measureId, measureLevelCode)
                .ifPresent(status -> {
                    response.setApprovalStatusCode(status.getApprovalStatusCode());
                    response.setToMeasureLevelCode(status.getToMeasureLevelCode());
                });

        return response;
    }
}