package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.application.port.LookUpCodeQueryUseCase;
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
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureDetailService implements NodeMeasureDetailUseCase {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;
    private final UserQueryPort userQueryPort;
    private final LookUpCodeQueryUseCase lookUpCodeQueryUseCase;

    @Override
    public NodeMeasureDetailResponse getMeasure(String trackingId) {
        NodeMeasure measure = nodeMeasureRepository.findByTrackingId(trackingId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "trackingId: " + trackingId));

        Optional<InitiativeContextDto> optionalInitiativeContextDto = initiativeContextQueryPort
                .findContextByInitiativeId(measure.getNodeInitiativeId());

        RegistrationSectionResponse registration = toRegistrationSection(measure, optionalInitiativeContextDto);

        NodeMeasureDetailResponse response = new NodeMeasureDetailResponse();
        response.setRegistration(registration);
        // TODO: specification/execution/realization sections
        return response;
    }

    private RegistrationSectionResponse toRegistrationSection(NodeMeasure measure,
            Optional<InitiativeContextDto> optionalInitiativeContextDto) {
        RegistrationSectionResponse section = new RegistrationSectionResponse();

        List<LookupCodeResponse> measureType = lookUpCodeQueryUseCase.getMeasureType("ko");

        section.setMeasureName(measure.getName());
        section.setMeasureType(resolveMeasureType(measureType, measure.getMeasureTypeCode()));

        ComMeasureStatusCode statusCode = ComMeasureStatusCode.fromCode(measure.getMeasureStatusCode());
        section.setStatus(ComCodeResponse.builder()
                .code(statusCode.getCode())
                .name(statusCode.getName())
                .build());

        Optional<User> optMeasureOwner = userQueryPort.findById(measure.getMeasureOwnerId());
        section.setMeasureOwner(toUserRef(optMeasureOwner));

        section.setPeriodStart(formatYearLabel(measure.getStartYear()));
        section.setPeriodEnd(formatYearLabel(measure.getEndYear()));

        ComCodeResponse legalEntity = comCodeQueryUseCase.getLegalEntityByCode(measure.getMeasureLegalEntityCode(), "ko");
        ComCodeResponse costCenter = comCodeQueryUseCase.getCostCenterByCode(measure.getMeasureCostCenterCode(), "ko");
        section.setLegalEntity(legalEntity);
        section.setCostCenter(costCenter);

        InitiativeContextDto context = optionalInitiativeContextDto.orElse(null);
        if (context != null) {
            section.setModule(toNodeRef(context.getModuleId(), context.getModuleName()));
            section.setWorkstream(toNodeRef(context.getWorkstreamId(), context.getWorkstreamName()));
            section.setProject(toNodeRef(context.getProjectId(), context.getProjectName()));
            section.setInitiative(toNodeRef(context.getInitiativeId(), context.getInitiativeName()));
        } else {
            section.setInitiative(toNodeRef(measure.getNodeInitiativeId(), null));
        }

        section.setApprovalHistories(Collections.emptyList());
        return section;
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

    private ComCodeResponse resolveMeasureType(List<LookupCodeResponse> candidates, String code) {
        if (code == null || code.isBlank() || candidates == null) {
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

    private UserRefResponse toUserRef(Optional<User> user) {
        if (user == null || user.isEmpty()) {
            return null;
        }
        UserRefResponse ref = new UserRefResponse();
        ref.setId(user.get().getId());
        ref.setName(user.get().getName());
        return ref;
    }
}
