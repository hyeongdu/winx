package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.application.port.NodeUpdateUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeNameDuplicateCheckPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeUpdatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureNameUpdateUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeUpdateService implements NodeUpdateUseCase {

    private final NodeUpdatePort nodeUpdatePort;
    private final NodeNameDuplicateCheckPort nodeNameDuplicateCheckPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final MeasureNameUpdateUseCase measureNameUpdateUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_RENAME_NODE')")
    public NodeUpdateResult update(NodeUpdateCommand command) {
        if (command.getName() == null || command.getName().isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        Long userId = resolveUserId();
        resolveUser(userId);

        String updId = String.valueOf(userId);
        LocalDateTime updDtm = AppClock.nowDateTime();

        switch (command.getType()) {
            case MODULE -> updateModule(command, updId, updDtm);
            case WORKSTREAM -> updateWorkstream(command, updId, updDtm);
            case PROJECT -> updateProject(command, updId, updDtm);
            case INITIATIVE -> updateInitiative(command, updId, updDtm);
            case MEASURE -> updateMeasure(command);
            default -> throw new CustomApiException(BaseErrorCode.NODE_UPDATE_UNSUPPORTED_TYPE);
        }

        return new NodeUpdateResult(command.getId(), command.getType(), command.getName());
    }

    private void updateModule(NodeUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeModule module = nodeUpdatePort.findModuleById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(module.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        Long folderId = module.getNodeFolderId();
        if (folderId != null) {
            if (nodeNameDuplicateCheckPort.existsModuleNameByFolderId(folderId, command.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else if (nodeNameDuplicateCheckPort.existsModuleNameByBusinessId(businessId, command.getName(), module.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        module.rename(command.getName(), updId, updDtm);
    }

    private void updateWorkstream(NodeUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeWorkstream workstream = nodeUpdatePort.findWorkstreamById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(workstream.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        if (nodeNameDuplicateCheckPort.existsWorkstreamNameByModuleId(
                workstream.getNodeModuleId(), command.getName(), workstream.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        workstream.rename(command.getName(), updId, updDtm);
    }

    private void updateProject(NodeUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeProject project = nodeUpdatePort.findProjectById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(project.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        if (nodeNameDuplicateCheckPort.existsProjectNameByWorkstreamId(
                project.getNodeWorkstreamId(), command.getName(), project.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        project.rename(command.getName(), updId, updDtm);
    }

    private void updateInitiative(NodeUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeUpdatePort.findInitiativeById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(initiative.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        if (initiative.getNodeProjectId() != null) {
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByProjectId(
                    initiative.getNodeProjectId(), command.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else if (initiative.getNodeWorkstreamId() != null) {
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByWorkstreamId(
                    initiative.getNodeWorkstreamId(), command.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else {
            throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND);
        }
        initiative.rename(command.getName(), updId, updDtm);
    }

    private void updateMeasure(NodeUpdateCommand command) {
        measureNameUpdateUseCase.updateName(command.getBusinessId(), command.getId(), command.getName());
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
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_BUSINESS_MISMATCH);
        }
    }

    private Long requireBusinessId(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_BUSINESS_NOT_FOUND);
        }
        return businessId;
    }
}
