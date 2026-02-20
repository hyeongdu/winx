package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeMoveCommand;
import com.lge.winx.biz.biznodes.application.port.NodeMoveUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeMovePort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NodeMoveService implements NodeMoveUseCase {

    private final NodeMovePort nodeMovePort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Override
    public void move(NodeMoveCommand command) {
        Long userId = resolveUserId();
        User user = resolveUser(userId);
        validatePermission(user, userId, command.getBusinessId());

        String updId = String.valueOf(userId);
        LocalDateTime updDtm = AppClock.nowDateTime();

        if (log.isInfoEnabled()) {
            log.info(
                    "===> [NodeMove] request. businessId={}, nodeType={}, nodeId={}, toParentType={}, toParentId={}",
                    command.getBusinessId(),
                    command.getNodeType(),
                    command.getNodeId(),
                    command.getToParentType(),
                    command.getToParentId());
        }

        boolean changed = switch (command.getNodeType()) {
            case MODULE -> moveModule(command, updId, updDtm);
            case WORKSTREAM -> moveWorkstream(command, updId, updDtm);
            case PROJECT -> moveProject(command, updId, updDtm);
            case INITIATIVE -> moveInitiative(command, updId, updDtm);
            case MEASURE -> moveMeasure(command, updId, updDtm);
            default -> throw new CustomApiException(BaseErrorCode.NODE_MOVE_UNSUPPORTED_TYPE);
        };

        if (log.isInfoEnabled()) {
            log.info(
                    "===> [NodeMove] done. businessId={}, nodeType={}, nodeId={}, toParentType={}, toParentId={}, changed={}",
                    command.getBusinessId(),
                    command.getNodeType(),
                    command.getNodeId(),
                    command.getToParentType(),
                    command.getToParentId(),
                    changed);
        }
    }

    private boolean moveModule(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        NodeModule module = nodeMovePort.findModuleById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), module.getNodeBusinessId(), module.getIsActive());
        validateTmpSource(module.getIsTmp());

        if (command.getToParentType() == NodeType.BUSINESS) {
            NodeBusiness business = nodeMovePort.findBusinessById(command.getToParentId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
            validateTargetBusinessAndActive(command.getBusinessId(), business.getId(), business.getIsActive());

            if (module.getNodeFolderId() == null) {
                return false;
            }
            if (nodeMovePort.existsModuleNameByBusinessId(command.getBusinessId(), module.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
            }
            module.moveToBusiness(updId, updDtm);
            // TODO: module 하위 active measure 중 실제 상위 경로 변경 건만 history(MOVE_NODE) batch 기록
            return true;
        }

        if (command.getToParentType() == NodeType.FOLDER) {
            NodeFolder folder = nodeMovePort.findFolderById(command.getToParentId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
            validateTargetBusinessAndActive(command.getBusinessId(), folder.getNodeBusinessId(), folder.getIsActive());

            if (command.getToParentId().equals(module.getNodeFolderId())) {
                return false;
            }
            if (nodeMovePort.existsModuleNameByFolderId(command.getToParentId(), module.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
            }
            module.moveToFolder(command.getToParentId(), updId, updDtm);
            // TODO: module 하위 active measure 중 실제 상위 경로 변경 건만 history(MOVE_NODE) batch 기록
            return true;
        }

        throw new CustomApiException(BaseErrorCode.NODE_MOVE_INVALID_PARENT_TYPE);
    }

    private boolean moveWorkstream(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        requireParentType(command.getToParentType(), NodeType.MODULE);

        NodeWorkstream workstream = nodeMovePort.findWorkstreamById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), workstream.getNodeBusinessId(), workstream.getIsActive());
        validateTmpSource(workstream.getIsTmp());

        NodeModule targetModule = nodeMovePort.findModuleById(command.getToParentId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
        validateTargetBusinessAndActive(command.getBusinessId(), targetModule.getNodeBusinessId(), targetModule.getIsActive());

        if (command.getToParentId().equals(workstream.getNodeModuleId())) {
            return false;
        }
        if (nodeMovePort.existsWorkstreamNameByModuleId(command.getToParentId(), workstream.getName(), workstream.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
        }
        workstream.moveToModule(command.getToParentId(), updId, updDtm);
        // TODO: workstream 하위 active measure 중 실제 상위 경로 변경 건만 history(MOVE_NODE) batch 기록
        return true;
    }

    private boolean moveProject(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        requireParentType(command.getToParentType(), NodeType.WORKSTREAM);

        NodeProject project = nodeMovePort.findProjectById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), project.getNodeBusinessId(), project.getIsActive());
        validateTmpSource(project.getIsTmp());

        NodeWorkstream targetWorkstream = nodeMovePort.findWorkstreamById(command.getToParentId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
        validateTargetBusinessAndActive(command.getBusinessId(), targetWorkstream.getNodeBusinessId(), targetWorkstream.getIsActive());

        if (command.getToParentId().equals(project.getNodeWorkstreamId())) {
            return false;
        }
        if (nodeMovePort.existsProjectNameByWorkstreamId(command.getToParentId(), project.getName(), project.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
        }
        project.moveToWorkstream(command.getToParentId(), updId, updDtm);
        // TODO: project 하위 active measure 중 실제 상위 경로 변경 건만 history(MOVE_NODE) batch 기록
        return true;
    }

    private boolean moveInitiative(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeMovePort.findInitiativeById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), initiative.getNodeBusinessId(), initiative.getIsActive());
        validateTmpSource(initiative.getIsTmp());

        if (command.getToParentType() == NodeType.PROJECT) {
            NodeProject targetProject = nodeMovePort.findProjectById(command.getToParentId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
            validateTargetBusinessAndActive(command.getBusinessId(), targetProject.getNodeBusinessId(), targetProject.getIsActive());

            if (command.getToParentId().equals(initiative.getNodeProjectId())) {
                return false;
            }
            if (nodeMovePort.existsInitiativeNameByProjectId(command.getToParentId(), initiative.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
            }
            initiative.moveToProject(command.getToParentId(), updId, updDtm);
            // TODO: initiative 하위 active measure 중 실제 상위 경로 변경 건만 history(MOVE_NODE) batch 기록
            return true;
        }

        if (command.getToParentType() == NodeType.WORKSTREAM) {
            NodeWorkstream targetWorkstream = nodeMovePort.findWorkstreamById(command.getToParentId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
            validateTargetBusinessAndActive(command.getBusinessId(), targetWorkstream.getNodeBusinessId(), targetWorkstream.getIsActive());

            if (command.getToParentId().equals(initiative.getNodeWorkstreamId()) && initiative.getNodeProjectId() == null) {
                return false;
            }
            if (nodeMovePort.existsInitiativeNameByWorkstreamId(command.getToParentId(), initiative.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
            }
            initiative.moveToWorkstream(command.getToParentId(), updId, updDtm);
            // TODO: initiative 하위 active measure 중 실제 상위 경로 변경 건만 history(MOVE_NODE) batch 기록
            return true;
        }

        throw new CustomApiException(BaseErrorCode.NODE_MOVE_INVALID_PARENT_TYPE);
    }

    private boolean moveMeasure(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        requireParentType(command.getToParentType(), NodeType.INITIATIVE);

        NodeMeasure measure = nodeMovePort.findMeasureById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), measure.getNodeBusinessId(), measure.getIsActive());

        NodeInitiative targetInitiative = nodeMovePort.findInitiativeById(command.getToParentId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
        validateTargetBusinessAndActive(
                command.getBusinessId(), targetInitiative.getNodeBusinessId(), targetInitiative.getIsActive());

        if (command.getToParentId().equals(measure.getNodeInitiativeId())) {
            return false;
        }
        if (nodeMovePort.existsMeasureNameByInitiativeId(command.getToParentId(), measure.getName(), measure.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
        }
        measure.setNodeInitiativeId(command.getToParentId());
        measure.setUpdId(updId);
        measure.setUpdDtm(updDtm);
        // TODO: measure 이동 history(MOVE_NODE) batch 기록 로직 연결
        // - 대상: is_active=true + 실제 상위 경로 변경 건
        // - is_changed_node_initiative_id=true, is_changed_node_module_id는 실제 변경 여부 기준
        return true;
    }

    private void requireParentType(NodeType actual, NodeType expected) {
        if (actual != expected) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_INVALID_PARENT_TYPE);
        }
    }

    private void validateSourceBusinessAndActive(Long requestBusinessId, Long sourceBusinessId, Boolean sourceActive) {
        if (requestBusinessId == null || !requestBusinessId.equals(sourceBusinessId)) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_BUSINESS_MISMATCH);
        }
        if (!Boolean.TRUE.equals(sourceActive)) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_INACTIVE_SOURCE);
        }
    }

    private void validateTargetBusinessAndActive(Long requestBusinessId, Long targetBusinessId, Boolean targetActive) {
        if (requestBusinessId == null || !requestBusinessId.equals(targetBusinessId)) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_BUSINESS_MISMATCH);
        }
        if (!Boolean.TRUE.equals(targetActive)) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_INACTIVE_TARGET);
        }
    }

    private void validateTmpSource(Boolean isTmp) {
        if (Boolean.TRUE.equals(isTmp)) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_TMP_NOT_ALLOWED);
        }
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

    private void validatePermission(User user, Long userId, Long businessId) {
        if (Boolean.TRUE.equals(user.getIsAdmin())) {
            return;
        }
        // TODO: Spring Security 적용 시 @PreAuthorize 기반 권한 검증으로 변경
        String roleCode = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId).orElse(null);
        Role role = Role.fromCode(roleCode);
        if (role != Role.PMO) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_UNAUTHORIZED);
        }
    }
}
