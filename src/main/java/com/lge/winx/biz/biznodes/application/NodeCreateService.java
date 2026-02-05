package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeBusinessPathQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeCreatePort;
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
    private final NodeBusinessPathQueryPort nodeBusinessPathQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Override
    public NodeCreateResult create(NodeCreateCommand command) {
        // 담당자 중복 체크
        validateStaffing(command);

        Long userId = resolveUserId();
        User user = resolveUser(userId);

        Long businessId = resolveBusinessId(command.getType(), command.getParentType(), command.getParentId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);

        String regId = String.valueOf(userId);
        LocalDateTime regDtm = AppClock.nowDateTime();

        Long id = createByType(command, regId, regDtm);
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
        if (Boolean.TRUE.equals(user.getIsAdmin())) {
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

    private Long resolveBusinessId(NodeType type, NodeType parentType, Long parentId) {
        if (type == NodeType.MODULE && parentType == NodeType.BUSINESS) {
            NodeBusiness business = nodeCreatePort.findBusiness(parentId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
            return business.getId();
        }
        if (type == NodeType.MODULE && parentType == NodeType.FOLDER) {
            return nodeBusinessPathQueryPort.findBusinessIdByFolderId(parentId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (type == NodeType.WORKSTREAM && parentType == NodeType.MODULE) {
            return nodeBusinessPathQueryPort.findBusinessIdByModuleId(parentId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (type == NodeType.PROJECT && parentType == NodeType.WORKSTREAM) {
            return nodeBusinessPathQueryPort.findBusinessIdByProjectId(parentId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (type == NodeType.INITIATIVE && parentType == NodeType.WORKSTREAM) {
            return nodeBusinessPathQueryPort.findBusinessIdByWorkstreamId(parentId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (type == NodeType.INITIATIVE && parentType == NodeType.PROJECT) {
            return nodeBusinessPathQueryPort.findBusinessIdByProjectId(parentId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        throw new CustomApiException(BaseErrorCode.NODE_CREATE_INVALID_PARENT);
    }

    private Long createByType(NodeCreateCommand command, String regId, LocalDateTime regDtm) {
        return switch (command.getType()) {
            case MODULE -> createModule(command, regId, regDtm);
            case WORKSTREAM -> createWorkstream(command, regId, regDtm);
            case PROJECT -> createProject(command, regId, regDtm);
            case INITIATIVE -> createInitiative(command, regId, regDtm);
            default -> throw new CustomApiException(BaseErrorCode.NODE_CREATE_UNSUPPORTED_TYPE);
        };
    }

    private Long createModule(NodeCreateCommand command, String regId, LocalDateTime regDtm) {
        Long nodeBusinessId = null;
        Long nodeFolderId = null;
        if (command.getParentType() == NodeType.BUSINESS) {
            nodeBusinessId = command.getParentId();
        } else {
            nodeFolderId = command.getParentId();
        }
        NodeModule module = NodeModule.create(
                command.getName(),
                nodeBusinessId,
                nodeFolderId,
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveModule(module);
    }

    private Long createWorkstream(NodeCreateCommand command, String regId, LocalDateTime regDtm) {
        NodeWorkstream workstream = NodeWorkstream.create(
                command.getName(),
                command.getParentId(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveWorkstream(workstream);
    }

    private Long createProject(NodeCreateCommand command, String regId, LocalDateTime regDtm) {
        NodeProject project = NodeProject.create(
                command.getName(),
                command.getParentId(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveProject(project);
    }

    private Long createInitiative(NodeCreateCommand command, String regId, LocalDateTime regDtm) {
        Long nodeWorkstreamId = null;
        Long nodeProjectId = null;
        if (command.getParentType() == NodeType.PROJECT) {
            nodeProjectId = command.getParentId();
        } else {
            nodeWorkstreamId = command.getParentId();
        }
        NodeInitiative initiative = NodeInitiative.create(
                command.getName(),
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

    private Long resolveUserId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_USER_NOT_FOUND);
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
