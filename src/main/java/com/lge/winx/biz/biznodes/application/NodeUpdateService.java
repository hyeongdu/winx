package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.application.port.NodeUpdateUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeUpdatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureNameUpdateUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeUpdateService implements NodeUpdateUseCase {

    private final NodeUpdatePort nodeUpdatePort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final MeasureNameUpdateUseCase measureNameUpdateUseCase;

    @Override
    public NodeUpdateResult update(NodeUpdateCommand command) {
        if (command.getName() == null || command.getName().isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        Long userId = resolveUserId();
        User user = resolveUser(userId);

        String updId = String.valueOf(userId);
        LocalDateTime updDtm = AppClock.nowDateTime();

        switch (command.getType()) {
            case MODULE -> updateModule(command, user, userId, updId, updDtm);
            case WORKSTREAM -> updateWorkstream(command, user, userId, updId, updDtm);
            case PROJECT -> updateProject(command, user, userId, updId, updDtm);
            case INITIATIVE -> updateInitiative(command, user, userId, updId, updDtm);
            case MEASURE -> updateMeasure(command, user, userId);
            default -> throw new CustomApiException(BaseErrorCode.NODE_UPDATE_UNSUPPORTED_TYPE);
        }

        return new NodeUpdateResult(command.getId(), command.getType(), command.getName());
    }

    private void updateModule(NodeUpdateCommand command, User user, Long userId, String updId, LocalDateTime updDtm) {
        NodeModule module = nodeUpdatePort.findModuleById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(module.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);

        Long folderId = module.getNodeFolderId();
        if (folderId != null) {
            if (nodeUpdatePort.existsModuleNameByFolderId(folderId, command.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_UPDATE_DUPLICATE_NAME);
            }
        } else {
            if (nodeUpdatePort.existsModuleNameByBusinessId(businessId, command.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_UPDATE_DUPLICATE_NAME);
            }
        }
        module.rename(command.getName(), updId, updDtm);
    }

    private void updateWorkstream(NodeUpdateCommand command, User user, Long userId, String updId,
            LocalDateTime updDtm) {
        NodeWorkstream workstream = nodeUpdatePort.findWorkstreamById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(workstream.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);

        if (nodeUpdatePort.existsWorkstreamNameByModuleId(
                workstream.getNodeModuleId(), command.getName(), workstream.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_DUPLICATE_NAME);
        }
        workstream.rename(command.getName(), updId, updDtm);
    }

    private void updateProject(NodeUpdateCommand command, User user, Long userId, String updId, LocalDateTime updDtm) {
        NodeProject project = nodeUpdatePort.findProjectById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(project.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);

        if (nodeUpdatePort.existsProjectNameByWorkstreamId(
                project.getNodeWorkstreamId(), command.getName(), project.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_DUPLICATE_NAME);
        }
        project.rename(command.getName(), updId, updDtm);
    }

    private void updateInitiative(NodeUpdateCommand command, User user, Long userId, String updId,
            LocalDateTime updDtm) {
        NodeInitiative initiative = nodeUpdatePort.findInitiativeById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(initiative.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);

        if (initiative.getNodeProjectId() != null) {
            if (nodeUpdatePort.existsInitiativeNameByProjectId(
                    initiative.getNodeProjectId(), command.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_UPDATE_DUPLICATE_NAME);
            }
        } else if (initiative.getNodeWorkstreamId() != null) {
            if (nodeUpdatePort.existsInitiativeNameByWorkstreamId(
                    initiative.getNodeWorkstreamId(), command.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_UPDATE_DUPLICATE_NAME);
            }
        } else {
            throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND);
        }
        initiative.rename(command.getName(), updId, updDtm);
    }

    private void updateMeasure(NodeUpdateCommand command, User user, Long userId) {
        validatePermission(user, userId, command.getBusinessId());
        measureNameUpdateUseCase.updateName(command.getBusinessId(), command.getId(), command.getName());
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
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_BUSINESS_MISMATCH);
        }
    }

    private void validatePermission(User user, Long userId, Long businessId) {
        if (Boolean.TRUE.equals(user.getIsAdmin())) {
            return;
        }
        // TODO: Spring Security 적용 시 @PreAuthorize 기반 권한 검증으로 변경
        String roleCode = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId)
                .orElse(null);
        Role role = Role.fromCode(roleCode);
        if (role != Role.PMO) {
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_UNAUTHORIZED);
        }
    }

    private Long requireBusinessId(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_BUSINESS_NOT_FOUND);
        }
        return businessId;
    }
}
