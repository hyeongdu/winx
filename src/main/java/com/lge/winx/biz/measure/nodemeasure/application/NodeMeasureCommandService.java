package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.biz.measure.nodemeasure.domain.TrackingIdGenerator;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureCommandService implements NodeMeasureCommandUseCase {

    private final UserBusinessRoleQueryUseCase userBusinessRoleUseCase;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final TrackingIdGenerator trackingIdGenerator;
    private final NodeTreeQueryPort nodeTreeQueryPort;

    @Override
    public Long create(CreateNodeMeasureRequest request) {
        Long businessId = request.getBusinessId();

        String registerId = ContextInfoUtil.getContextMemberNoToString();

        //비즈니스 존재 여부 확인
        Optional<NodeBusiness> optNodeBusiness = nodeTreeQueryPort.findBusinessById(businessId);
        if (optNodeBusiness.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.NODE_BUSINESS_NOT_FOUND);
        }


        // 메저명 중복 확인
        if (nodeMeasureQueryPort.existsByBusinessIdAndName(businessId, request.getName())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
        }

        Optional<String> roleCode = userBusinessRoleUseCase.findRoleCode(request.getMeasureOwnerId(), businessId);

        if (roleCode.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
        }

        Role role = Role.fromCode(roleCode.get());

//        if (!role.equals(Role.MEASURE_OWNER)) {
//            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
//        }


        //TODO: 할당

        NodeMeasureCreateCommand command = new NodeMeasureCreateCommand();
        command.setTrackingId(trackingIdGenerator.generate());
        command.setRegId(registerId);
        command.setBusinessId(businessId);
        command.setMeasureLevelCode("00");
        command.setMeasureStatusCode("00");
        command.setName(request.getName());
        command.setInitiativeId(request.getInitiativeId());
        command.setOwnerId(request.getMeasureOwnerId());
        command.setPmoId(request.getPmoId());
        command.setModuleLeaderId(request.getModuleLeaderId());
        command.setModuleControllerId(request.getModuleControllerId());
        command.setBoardCoachId(request.getBoardCoachId());
        return nodeMeasureCommandPort.save(command);
    }
}
