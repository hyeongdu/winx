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
import com.lge.winx.biz.biznodes.persistence.port.NodeMoveNameCheckPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeMoveNodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureImpactQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureMoveHistorySaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NodeMoveService implements NodeMoveUseCase {

    private final NodeMoveNodeQueryPort nodeMoveNodeQueryPort;
    private final NodeMoveNameCheckPort nodeMoveNameCheckPort;
    private final MeasureImpactQueryUseCase measureImpactQueryUseCase;
    private final MeasureMoveHistorySaveUseCase measureMoveHistorySaveUseCase;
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
                    "===> [NodeMove] done. businessId={}, nodeType={}, nodeId={}, toParentType={}, toParentId={}, changed= {}",
                    command.getBusinessId(),
                    command.getNodeType(),
                    command.getNodeId(),
                    command.getToParentType(),
                    command.getToParentId(),
                    changed);
        }
    }

    // 모듈 이동 (measure history 기록 불필요 - module, ini 변경 없음)
    private boolean moveModule(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        NodeModule module = nodeMoveNodeQueryPort.findModuleById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), module.getNodeBusinessId(), module.getIsActive());
        validateTmpSource(module.getIsTmp());

        // move: folder 하위 -> business 하위
        if (command.getToParentType() == NodeType.BUSINESS) {
            // 이미 business 직속(module.folderId == null)인 경우는 실제 변경이 없으므로 no-op 처리
            // No-op: already business-direct (module.folderId == null).
            if (module.getNodeFolderId() == null) {
                return false;
            }

            NodeBusiness business = nodeMoveNodeQueryPort.findBusinessById(command.getToParentId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
            validateTargetBusinessAndActive(command.getBusinessId(), business.getId(), business.getIsActive());
            if (nodeMoveNameCheckPort.existsModuleNameByBusinessId(command.getBusinessId(), module.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
            }
            module.moveToBusiness(updId, updDtm);
            return true;
        }

        // move: business 하위 -> folder 하위
        if (command.getToParentType() == NodeType.FOLDER) {
            // No-op: already under the same folder.
            if (command.getToParentId().equals(module.getNodeFolderId())) {
                return false;
            }

            NodeFolder folder = nodeMoveNodeQueryPort.findFolderById(command.getToParentId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
            validateTargetBusinessAndActive(command.getBusinessId(), folder.getNodeBusinessId(), folder.getIsActive());

            if (nodeMoveNameCheckPort.existsModuleNameByFolderId(command.getToParentId(), module.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
            }
            module.moveToFolder(command.getToParentId(), updId, updDtm);
            return true;
        }

        throw new CustomApiException(BaseErrorCode.NODE_MOVE_INVALID_PARENT_TYPE);
    }

    // 워크스트림 이동 (measure history 기록 필요 - module 변경 있음, ini 변경 없음)
    private boolean moveWorkstream(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        requireParentType(command.getToParentType(), NodeType.MODULE);

        NodeWorkstream workstream = nodeMoveNodeQueryPort.findWorkstreamById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), workstream.getNodeBusinessId(), workstream.getIsActive());
        validateTmpSource(workstream.getIsTmp());

        // No-op: already under the same module.
        if (command.getToParentId().equals(workstream.getNodeModuleId())) {
            return false;
        }

        Long fromModuleId = workstream.getNodeModuleId();
        
        NodeModule targetModule = nodeMoveNodeQueryPort.findModuleById(command.getToParentId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
        validateTargetBusinessAndActive(command.getBusinessId(), targetModule.getNodeBusinessId(), targetModule.getIsActive());
        validateTmpTarget(targetModule.getIsTmp());
        
        if (nodeMoveNameCheckPort.existsWorkstreamNameByModuleId(command.getToParentId(), workstream.getName(), workstream.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
        }
        workstream.moveToModule(command.getToParentId(), updId, updDtm);
        // moveWorkstream target parent is module, so parentId itself is the toModuleId.
        Long toModuleId = command.getToParentId();
        if (!fromModuleId.equals(toModuleId)) {
            List<NodeMeasure> impactedMeasures = measureImpactQueryUseCase.findActiveMeasuresByWorkstreamId(workstream.getId());
            saveMoveHistories(impactedMeasures, fromModuleId, toModuleId, false, updId);
        }
        return true;
    }

    // 프로젝트 이동 (measure history 기록 필요 - module 변경 있을 수도 있음 (다른 module 하위의 workstream으로 이동 시), ini 변경 없음)
    private boolean moveProject(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        requireParentType(command.getToParentType(), NodeType.WORKSTREAM);

        NodeProject project = nodeMoveNodeQueryPort.findProjectById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), project.getNodeBusinessId(), project.getIsActive());
        validateTmpSource(project.getIsTmp());

        // No-op: already under the same workstream.
        if (command.getToParentId().equals(project.getNodeWorkstreamId())) {
            return false;
        }

        Long fromModuleId = requireModuleIdByWorkstreamId(project.getNodeWorkstreamId());
        
        NodeWorkstream targetWorkstream = nodeMoveNodeQueryPort.findWorkstreamById(command.getToParentId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
        validateTargetBusinessAndActive(command.getBusinessId(), targetWorkstream.getNodeBusinessId(), targetWorkstream.getIsActive());
        validateTmpTarget(targetWorkstream.getIsTmp());
        Long toModuleId = targetWorkstream.getNodeModuleId();
        
        if (nodeMoveNameCheckPort.existsProjectNameByWorkstreamId(command.getToParentId(), project.getName(), project.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
        }
        project.moveToWorkstream(command.getToParentId(), updId, updDtm);

        if (!fromModuleId.equals(toModuleId)) {
            List<NodeMeasure> impactedMeasures = measureImpactQueryUseCase.findActiveMeasuresByProjectId(project.getId());
            saveMoveHistories(impactedMeasures, fromModuleId, toModuleId, false, updId);
        }
        return true;
    }

    // 이니셔티브 이동 (measure history 기록 필요 - module 변경 있울 수도, ini 변경 없음)
    private boolean moveInitiative(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeMoveNodeQueryPort.findInitiativeById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), initiative.getNodeBusinessId(), initiative.getIsActive());
        validateTmpSource(initiative.getIsTmp());

        if (command.getToParentType() == NodeType.PROJECT) {
            // No-op: already under the same project.
            if (command.getToParentId().equals(initiative.getNodeProjectId())) {
                return false;
            }

            NodeProject targetProject = nodeMoveNodeQueryPort.findProjectById(command.getToParentId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
            validateTargetBusinessAndActive(command.getBusinessId(), targetProject.getNodeBusinessId(), targetProject.getIsActive());
            validateTmpTarget(targetProject.getIsTmp());
            Long fromModuleId = requireModuleIdByInitiativeId(initiative.getId());
            Long toModuleId = requireModuleIdByWorkstreamId(targetProject.getNodeWorkstreamId());
            if (nodeMoveNameCheckPort.existsInitiativeNameByProjectId(command.getToParentId(), initiative.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
            }
            initiative.moveToProject(command.getToParentId(), updId, updDtm);
            if (!fromModuleId.equals(toModuleId)) {
                List<NodeMeasure> impactedMeasures = measureImpactQueryUseCase.findActiveMeasuresByInitiativeId(initiative.getId());
                saveMoveHistories(impactedMeasures, fromModuleId, toModuleId, false, updId);
            }
            return true;
        }

        if (command.getToParentType() == NodeType.WORKSTREAM) {
            // No-op: already under the same workstream (and not project-bound).
            if (command.getToParentId().equals(initiative.getNodeWorkstreamId()) && initiative.getNodeProjectId() == null) {
                return false;
            }

            NodeWorkstream targetWorkstream = nodeMoveNodeQueryPort.findWorkstreamById(command.getToParentId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
            validateTargetBusinessAndActive(command.getBusinessId(), targetWorkstream.getNodeBusinessId(), targetWorkstream.getIsActive());
            validateTmpTarget(targetWorkstream.getIsTmp());
            Long fromModuleId = requireModuleIdByInitiativeId(initiative.getId());
            Long toModuleId = targetWorkstream.getNodeModuleId();
            if (nodeMoveNameCheckPort.existsInitiativeNameByWorkstreamId(command.getToParentId(), initiative.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
            }
            initiative.moveToWorkstream(command.getToParentId(), updId, updDtm);
            if (!fromModuleId.equals(toModuleId)) {
                List<NodeMeasure> impactedMeasures = measureImpactQueryUseCase.findActiveMeasuresByInitiativeId(initiative.getId());
                saveMoveHistories(impactedMeasures, fromModuleId, toModuleId, false, updId);
            }
            return true;
        }

        throw new CustomApiException(BaseErrorCode.NODE_MOVE_INVALID_PARENT_TYPE);
    }
    // 매저 이동 (measure history 기록 필요 - module 변경 있울 수도, ini 변경 있음)
    private boolean moveMeasure(NodeMoveCommand command, String updId, LocalDateTime updDtm) {
        requireParentType(command.getToParentType(), NodeType.INITIATIVE);

        NodeMeasure measure = measureImpactQueryUseCase.findMeasureById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND));
        validateSourceBusinessAndActive(command.getBusinessId(), measure.getNodeBusinessId(), measure.getIsActive());
        Long fromInitiativeId = measure.getNodeInitiativeId();

        // No-op: already under the same initiative.
        if (command.getToParentId().equals(fromInitiativeId)) {
            return false;
        }

        Long fromModuleId = requireModuleIdByInitiativeId(fromInitiativeId);

        NodeInitiative targetInitiative = nodeMoveNodeQueryPort.findInitiativeById(command.getToParentId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_TARGET_NOT_FOUND));
        validateTargetBusinessAndActive(
                command.getBusinessId(), targetInitiative.getNodeBusinessId(), targetInitiative.getIsActive());
        validateTmpTarget(targetInitiative.getIsTmp());
        Long toModuleId = requireModuleIdByInitiativeId(targetInitiative.getId());

        if (nodeMoveNameCheckPort.existsMeasureNameByInitiativeId(command.getToParentId(), measure.getName(), measure.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_DUPLICATE_NAME);
        }
        Long beforePmoId = measure.getPmoId();
        Long beforeModuleLeaderId = measure.getModuleLeaderId();
        Long beforeModuleControllerId = measure.getModuleControllerId();
        Long beforeBoardCoachId = measure.getBoardCoachId();

        measure.setNodeInitiativeId(command.getToParentId());
        // Move to initiative: fill only missing staffing fields from target initiative.
        if (measure.getPmoId() == null) {
            measure.setPmoId(targetInitiative.getPmoId());
        }
        if (measure.getModuleLeaderId() == null) {
            measure.setModuleLeaderId(targetInitiative.getModuleLeaderId());
        }
        if (measure.getModuleControllerId() == null) {
            measure.setModuleControllerId(targetInitiative.getModuleControllerId());
        }
        if (measure.getBoardCoachId() == null) {
            measure.setBoardCoachId(targetInitiative.getBoardCoachId());
        }
        measure.setUpdId(updId);
        measure.setUpdDtm(updDtm);
        saveMoveHistories(
                List.of(measure),
                fromModuleId,
                toModuleId,
                true,
                !java.util.Objects.equals(beforePmoId, measure.getPmoId()),
                !java.util.Objects.equals(beforeModuleLeaderId, measure.getModuleLeaderId()),
                !java.util.Objects.equals(beforeModuleControllerId, measure.getModuleControllerId()),
                !java.util.Objects.equals(beforeBoardCoachId, measure.getBoardCoachId()),
                updId);
        return true;
    }

    private void saveMoveHistories(List<NodeMeasure> measures, Long fromModuleId, Long toModuleId,
            boolean isInitiativeChanged, String regId) {
        saveMoveHistories(
                measures,
                fromModuleId,
                toModuleId,
                isInitiativeChanged,
                false,
                false,
                false,
                false,
                regId);
    }

    private void saveMoveHistories(List<NodeMeasure> measures, Long fromModuleId, Long toModuleId,
            boolean isInitiativeChanged,
            boolean isPmoChanged,
            boolean isModuleLeaderChanged,
            boolean isModuleControllerChanged,
            boolean isBoardCoachChanged,
            String regId) {
        if (measures == null || measures.isEmpty()) {
            return;
        }
        boolean isModuleChanged = !fromModuleId.equals(toModuleId);
        boolean hasNodeChange = isModuleChanged || isInitiativeChanged;
        boolean hasStaffingChange = isPmoChanged || isModuleLeaderChanged || isModuleControllerChanged || isBoardCoachChanged;
        if (!hasNodeChange && !hasStaffingChange) {
            return;
        }

        List<NodeMeasureHistoryChangeCommand> commands = new ArrayList<>();
        for (NodeMeasure measure : measures) {
            if (hasNodeChange) {
                commands.add(buildMoveHistoryCommand(
                        measure, fromModuleId, toModuleId, isModuleChanged, isInitiativeChanged));
            }

            if (hasStaffingChange) {
                commands.add(buildStaffingHistoryCommand(
                        measure,
                        fromModuleId,
                        toModuleId,
                        isPmoChanged,
                        isModuleLeaderChanged,
                        isModuleControllerChanged,
                        isBoardCoachChanged));
            }
        }
        measureMoveHistorySaveUseCase.saveMoveHistories(commands, regId);
    }

    private NodeMeasureHistoryChangeCommand buildMoveHistoryCommand(
            NodeMeasure measure,
            Long fromModuleId,
            Long toModuleId,
            boolean isModuleChanged,
            boolean isInitiativeChanged) {
        NodeMeasureHistoryChangeCommand command =
                NodeMeasureHistoryChangeCommandMapper.from(measure, fromModuleId, toModuleId);
        command.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.MOVE_NODE.getCode());
        command.setIsChangedNodeModuleId(isModuleChanged);
        command.setIsChangedNodeInitiativeId(isInitiativeChanged);
        return command;
    }

    private NodeMeasureHistoryChangeCommand buildStaffingHistoryCommand(
            NodeMeasure measure,
            Long fromModuleId,
            Long toModuleId,
            boolean isPmoChanged,
            boolean isModuleLeaderChanged,
            boolean isModuleControllerChanged,
            boolean isBoardCoachChanged) {
        NodeMeasureHistoryChangeCommand command =
                NodeMeasureHistoryChangeCommandMapper.from(measure, fromModuleId, toModuleId);
        command.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_STAFFING.getCode());
        command.setIsChangedPmoId(isPmoChanged);
        command.setIsChangedModuleLeaderId(isModuleLeaderChanged);
        command.setIsChangedModuleControllerId(isModuleControllerChanged);
        command.setIsChangedBoardCoachId(isBoardCoachChanged);
        return command;
    }

    private Long requireModuleIdByInitiativeId(Long initiativeId) {
        Long moduleId = nodeMoveNodeQueryPort.findModuleIdByInitiativeId(initiativeId);
        if (moduleId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND);
        }
        return moduleId;
    }

    private Long requireModuleIdByWorkstreamId(Long workstreamId) {
        Long moduleId = nodeMoveNodeQueryPort.findModuleIdByWorkstreamId(workstreamId);
        if (moduleId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_SOURCE_NOT_FOUND);
        }
        return moduleId;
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

    private void validateTmpTarget(Boolean isTmp) {
        if (Boolean.TRUE.equals(isTmp)) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_TMP_NOT_ALLOWED);
        }
    }

    private Long resolveUserId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_USER_NOT_FOUND);
        }
        return userId;
    }

    private User resolveUser(Long userId) {
        return userExistenceUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_USER_NOT_FOUND));
    }

    private void validatePermission(User user, Long userId, Long businessId) {
        if (Boolean.TRUE.equals(user.getIsAdmin())) {
            return;
        }
        Role role = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId)
                .map(Role::fromCode)
                .orElse(null);
        if (role != Role.PMO) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_UNAUTHORIZED);
        }
    }
}
