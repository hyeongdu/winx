package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeCreatePort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeCreateService implements NodeCreateUseCase {

    private final NodeCreatePort nodeCreatePort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final CandidateQueryUseCase candidateQueryUseCase;
    private final NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    private final InitiativeContextQueryUseCase initiativeContextQueryUseCase;

    @Override
    public NodeCreateResult create(NodeCreateCommand command) {
        // 담당자 중복 체크
        validateStaffing(command);

        Long userId = resolveUserId();
        User user = resolveUser(userId);

        Long businessId = resolveBusinessIdForCreate(command);
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);
        validateStaffingRoles(command, businessId);

        String regId = String.valueOf(userId);
        LocalDateTime regDtm = AppClock.nowDateTime();

        Long id = createByType(command, businessId, regId, regDtm);
        return new NodeCreateResult(id, command.getType(), command.getName());
    }

    private void validateStaffing(NodeCreateCommand command) {
        if (command.getPmoId() == null
                || command.getModuleLeaderId() == null
                || command.getModuleControllerId() == null
                || command.getBoardCoachId() == null) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_INVALID_STAFFING);
        }
        Set<Long> unique = new HashSet<>();
        unique.add(command.getPmoId());
        unique.add(command.getModuleLeaderId());
        unique.add(command.getModuleControllerId());
        unique.add(command.getBoardCoachId());
        if (unique.size() != 4) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_DUPLICATE_STAFFING);
        }
    }

    private void validatePermission(User user, Long userId, Long businessId) {
        if (userBusinessRoleQueryUseCase.isSystemAdmin(userId)) {
            return;
        }
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검사로 변경
        String roleCode = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId)
                .orElse(null);
        Role role = Role.fromCode(roleCode);
        if (role != Role.PMO) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_UNAUTHORIZED);
        }
    }

    private void validateStaffingRoles(NodeCreateCommand command, Long businessId) {
        validateEligibleStaffingUser(command.getPmoId(), businessId, CandidateType.PMO);
        validateEligibleStaffingUser(command.getModuleLeaderId(), businessId, CandidateType.MODULE_LEADER);
        validateEligibleStaffingUser(command.getModuleControllerId(), businessId, CandidateType.MODULE_CONTROLLER);
        validateEligibleStaffingUser(command.getBoardCoachId(), businessId, CandidateType.BOARD_COACH);
        if (command.getType() == NodeType.MEASURE) {
            validateEligibleStaffingUser(command.getMeasureOwnerId(), businessId, CandidateType.MEASURE_OWNER);
        }
    }

    private void validateEligibleStaffingUser(Long assigneeUserId, Long businessId, CandidateType candidateType) {
        if (assigneeUserId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_INVALID_STAFFING);
        }
        if (!candidateQueryUseCase.isEligibleForStaffing(assigneeUserId, businessId, candidateType)) {
            throw new CustomApiException(BaseErrorCode.ACCESS_DENIED);
        }
    }

    private Long createByType(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {
        return switch (command.getType()) {
            case MODULE -> createModule(command, businessId, regId, regDtm);
            case WORKSTREAM -> createWorkstream(command, businessId, regId, regDtm);
            case PROJECT -> createProject(command, businessId, regId, regDtm);
            case INITIATIVE -> createInitiative(command, businessId, regId, regDtm);
            case MEASURE -> createMeasure(command);
            default -> throw new CustomApiException(BaseErrorCode.NODE_CREATE_UNSUPPORTED_TYPE);
        };
    }

    private Long createModule(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {
        Long nodeFolderId = null;
        if (command.getParentType() == NodeType.BUSINESS) {
            nodeFolderId = null;
        } else {
            nodeFolderId = command.getParentId();
        }

        if (nodeFolderId != null) {
            if (nodeCreatePort.existsModuleNameByFolderId(nodeFolderId, command.getName())) {
                throw new CustomApiException(BaseErrorCode.NODE_CREATE_DUPLICATE_NAME);
            }
        } else {
            if (nodeCreatePort.existsModuleNameByBusinessId(businessId, command.getName())) {
                throw new CustomApiException(BaseErrorCode.NODE_CREATE_DUPLICATE_NAME);
            }
        }

        NodeModule module = NodeModule.create(
                command.getName(),
                businessId,
                nodeFolderId,
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveModule(module);
    }

    private Long createWorkstream(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {

        if (nodeCreatePort.existsWorkstreamNameByModuleId(command.getParentId(), command.getName())) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_DUPLICATE_NAME);
        }

        NodeWorkstream workstream = NodeWorkstream.create(
                command.getName(),
                businessId,
                command.getParentId(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveWorkstream(workstream);
    }

    private Long createProject(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {

        if (nodeCreatePort.existsProjectNameByWorkstreamId(command.getParentId(), command.getName())) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_DUPLICATE_NAME);
        }

        NodeProject project = NodeProject.create(
                command.getName(),
                businessId,
                command.getParentId(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveProject(project);
    }

    private Long createInitiative(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {
        Long nodeWorkstreamId = null;
        Long nodeProjectId = null;
        if (command.getParentType() == NodeType.PROJECT) {
            nodeProjectId = command.getParentId();
        } else {
            nodeWorkstreamId = command.getParentId();
        }

        if (nodeProjectId != null) {
            if (nodeCreatePort.existsInitiativeNameByProjectId(nodeProjectId, command.getName())) {
                throw new CustomApiException(BaseErrorCode.NODE_CREATE_DUPLICATE_NAME);
            }
        } else {
            if (nodeCreatePort.existsInitiativeNameByWorkstreamId(nodeWorkstreamId, command.getName())) {
                throw new CustomApiException(BaseErrorCode.NODE_CREATE_DUPLICATE_NAME);
            }
        }
        NodeInitiative initiative = NodeInitiative.create(
                command.getName(),
                businessId,
                nodeWorkstreamId,
                nodeProjectId,
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveInitiative(initiative);
    }

    private Long createMeasure(NodeCreateCommand command) {
        if (command.getMeasureOwnerId() == null) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_INVALID_STAFFING);
        }
        Long initiativeId = command.getParentId();
        var context = initiativeContextQueryUseCase.getContext(initiativeId);
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setName(command.getName());
        request.setBusinessId(command.getBusinessId());
        request.setModuleId(context.getModuleId());
        request.setWorkstreamId(context.getWorkstreamId());
        request.setProjectId(context.getProjectId());
        request.setInitiativeId(context.getInitiativeId());
        request.setMeasureOwnerId(command.getMeasureOwnerId());
        request.setPmoId(command.getPmoId());
        request.setModuleLeaderId(command.getModuleLeaderId());
        request.setModuleControllerId(command.getModuleControllerId());
        request.setBoardCoachId(command.getBoardCoachId());
        return nodeMeasureCommandUseCase.create(request);
    }

    private Long resolveBusinessIdForCreate(NodeCreateCommand command) {
        NodeType parentType = command.getParentType();
        Long parentId = command.getParentId();
        if (parentType == NodeType.BUSINESS) {
            return parentId;
        }
        if (parentType == NodeType.FOLDER) {
            return nodeCreatePort.findFolder(parentId)
                    .map(NodeFolder::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (parentType == NodeType.MODULE) {
            return nodeCreatePort.findModule(parentId)
                    .map(NodeModule::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (parentType == NodeType.WORKSTREAM) {
            return nodeCreatePort.findWorkstream(parentId)
                    .map(NodeWorkstream::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (parentType == NodeType.PROJECT) {
            return nodeCreatePort.findProject(parentId)
                    .map(NodeProject::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (parentType == NodeType.INITIATIVE) {
            return nodeCreatePort.findInitiative(parentId)
                    .map(NodeInitiative::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND);
    }

    private Long resolveUserId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    private User resolveUser(Long userId) {
        return userExistenceUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_CREATE_USER_NOT_FOUND));
    }

    private void validateBusinessMatch(Long requestBusinessId, Long resolvedBusinessId) {
        if (requestBusinessId == null || !requestBusinessId.equals(resolvedBusinessId)) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_BUSINESS_MISMATCH);
        }
    }
}
