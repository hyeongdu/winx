package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeMoveCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingSubtreeContext;
import com.lge.winx.biz.biznodes.application.port.NodeMoveUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingSubtreeUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeNameDuplicateCheckPort;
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
import java.util.Objects;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Slf4j
public class NodeMoveService implements NodeMoveUseCase {

    private final NodeMoveNodeQueryPort nodeMoveNodeQueryPort;
    private final NodeNameDuplicateCheckPort nodeNameDuplicateCheckPort;
    private final MeasureImpactQueryUseCase measureImpactQueryUseCase;
    private final MeasureMoveHistorySaveUseCase measureMoveHistorySaveUseCase;
    private final UserExistenceUseCase userExistenceUseCase;
    private final NodeStaffingSubtreeUseCase nodeStaffingSubtreeUseCase;

    public NodeMoveService(
            NodeMoveNodeQueryPort nodeMoveNodeQueryPort,
            NodeNameDuplicateCheckPort nodeNameDuplicateCheckPort,
            MeasureImpactQueryUseCase measureImpactQueryUseCase,
            MeasureMoveHistorySaveUseCase measureMoveHistorySaveUseCase,
            UserExistenceUseCase userExistenceUseCase,
            @Qualifier("inheritedNodeStaffingSubtreeUseCase")
            NodeStaffingSubtreeUseCase nodeStaffingSubtreeUseCase
    ) {
        this.nodeMoveNodeQueryPort = nodeMoveNodeQueryPort;
        this.nodeNameDuplicateCheckPort = nodeNameDuplicateCheckPort;
        this.measureImpactQueryUseCase = measureImpactQueryUseCase;
        this.measureMoveHistorySaveUseCase = measureMoveHistorySaveUseCase;
        this.userExistenceUseCase = userExistenceUseCase;
        this.nodeStaffingSubtreeUseCase = nodeStaffingSubtreeUseCase;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_CREATE')")
    public void move(NodeMoveCommand command) {
        Long userId = resolveUserId();
        resolveUser(userId);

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
            if (nodeNameDuplicateCheckPort.existsModuleNameByBusinessId(command.getBusinessId(), module.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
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

            if (nodeNameDuplicateCheckPort.existsModuleNameByFolderId(command.getToParentId(), module.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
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
        
        if (nodeNameDuplicateCheckPort.existsWorkstreamNameByModuleId(command.getToParentId(), workstream.getName(), workstream.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        workstream.moveToModule(command.getToParentId(), updId, updDtm);
        // 워크스트림 이동 시 하위 노드들의 staffing을 부모 기준으로 동기화
        syncMovedWorkstreamStaffing(workstream, targetModule, updId, updDtm);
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
        
        if (nodeNameDuplicateCheckPort.existsProjectNameByWorkstreamId(command.getToParentId(), project.getName(), project.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        project.moveToWorkstream(command.getToParentId(), updId, updDtm);
        // 프로젝트 이동 시 하위 노드들의 staffing을 부모 기준으로 동기화
        syncMovedProjectStaffing(project, targetWorkstream, updId, updDtm);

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
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByProjectId(command.getToParentId(), initiative.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
            initiative.moveToProject(command.getToParentId(), updId, updDtm);
            // 이니셔티브 이동 시 하위 노드들의 staffing을 부모 기준으로 동기화
            syncMovedInitiativeStaffing(initiative, targetProject.getPmoId(), targetProject.getModuleLeaderId(),
                    targetProject.getModuleControllerId(), targetProject.getBoardCoachId(), updId, updDtm);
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
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByWorkstreamId(command.getToParentId(), initiative.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
            initiative.moveToWorkstream(command.getToParentId(), updId, updDtm);
            // 이니셔티브 이동 시 하위 노드들의 staffing을 부모 기준으로 동기화
            syncMovedInitiativeStaffing(initiative, targetWorkstream.getPmoId(), targetWorkstream.getModuleLeaderId(),
                    targetWorkstream.getModuleControllerId(), targetWorkstream.getBoardCoachId(), updId, updDtm);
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

        if (nodeNameDuplicateCheckPort.existsMeasureNameByInitiativeId(command.getToParentId(), measure.getName(), measure.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        Long beforePmoId = measure.getPmoId();
        Long beforeModuleLeaderId = measure.getModuleLeaderId();
        Long beforeModuleControllerId = measure.getModuleControllerId();
        Long beforeBoardCoachId = measure.getBoardCoachId();

        measure.setNodeInitiativeId(command.getToParentId());
        // measure는 leaf라 subtree sync 대상은 아니다.
        // detached=false이면 새 initiative staffing으로 즉시 맞추고,
        // detached=true이면 자기 staffing을 그대로 유지한다.
        if (!Boolean.TRUE.equals(measure.getIsAuthInheritanceDetached())) {
            measure.setPmoId(targetInitiative.getPmoId());
            measure.setModuleLeaderId(targetInitiative.getModuleLeaderId());
            measure.setModuleControllerId(targetInitiative.getModuleControllerId());
            measure.setBoardCoachId(targetInitiative.getBoardCoachId());
        }
        measure.setUpdId(updId);
        measure.setUpdDtm(updDtm);
        if (hasAnyStaffingChanged(
                beforePmoId, beforeModuleLeaderId, beforeModuleControllerId, beforeBoardCoachId,
                measure.getPmoId(), measure.getModuleLeaderId(), measure.getModuleControllerId(), measure.getBoardCoachId())) {
            log.info(
                    "===> [NodeMove] Measure staffing changed by MOVE. measureId={}, businessId={}, detached={}, before=[pmo={}, leader={}, controller={}, coach={}], after=[pmo={}, leader={}, controller={}, coach={}]",
                    measure.getId(),
                    measure.getNodeBusinessId(),
                    measure.getIsAuthInheritanceDetached(),
                    beforePmoId, beforeModuleLeaderId, beforeModuleControllerId, beforeBoardCoachId,
                    measure.getPmoId(), measure.getModuleLeaderId(), measure.getModuleControllerId(), measure.getBoardCoachId());
        }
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

    private void syncMovedWorkstreamStaffing(NodeWorkstream workstream, NodeModule targetModule, String updId,
            LocalDateTime updDtm) {
        // detached=false면 새 부모(module) staffing을 따르고,
        // detached=true면 자기 staffing을 유지한 채 하위 subtree의 기준점 역할만 한다.
        Long nextPmoId = Boolean.TRUE.equals(workstream.getIsAuthInheritanceDetached())
                ? workstream.getPmoId() : targetModule.getPmoId();
        Long nextLeaderId = Boolean.TRUE.equals(workstream.getIsAuthInheritanceDetached())
                ? workstream.getModuleLeaderId() : targetModule.getModuleLeaderId();
        Long nextControllerId = Boolean.TRUE.equals(workstream.getIsAuthInheritanceDetached())
                ? workstream.getModuleControllerId() : targetModule.getModuleControllerId();
        Long nextCoachId = Boolean.TRUE.equals(workstream.getIsAuthInheritanceDetached())
                ? workstream.getBoardCoachId() : targetModule.getBoardCoachId();

        boolean staffingChanged = hasAnyStaffingChanged(
                workstream.getPmoId(), workstream.getModuleLeaderId(),
                workstream.getModuleControllerId(), workstream.getBoardCoachId(),
                nextPmoId, nextLeaderId, nextControllerId, nextCoachId);

        // 자기 자신의 staffing은 실제 차이가 있을 때만 update 한다.
        // 반면 subtree sync는 항상 호출한다.
        // 이유는 자기 값이 그대로여도 하위 detached=false 노드가 아직 부모와 4명 전체가
        // 맞지 않을 수 있어서, 이동 시점에 하위를 다시 정규화해야 하기 때문이다.
        if (staffingChanged) {
            workstream.changeStaffing(nextPmoId, nextLeaderId, nextControllerId, nextCoachId,
                    workstream.getIsAuthInheritanceDetached(), updId, updDtm);
        }
        nodeStaffingSubtreeUseCase.syncStaffingToSubtree(
                buildInheritedSubtreeContext(
                        NodeType.WORKSTREAM,
                        workstream.getId(),
                        workstream.getNodeBusinessId(),
                        nextPmoId,
                        nextLeaderId,
                        nextControllerId,
                        nextCoachId,
                        updId,
                        updDtm));
    }

    private void syncMovedProjectStaffing(NodeProject project, NodeWorkstream targetWorkstream, String updId,
            LocalDateTime updDtm) {
        // project도 동일하게 detached=false면 새 workstream staffing을 따르고,
        // detached=true면 자기 staffing을 유지한다.
        Long nextPmoId = Boolean.TRUE.equals(project.getIsAuthInheritanceDetached())
                ? project.getPmoId() : targetWorkstream.getPmoId();
        Long nextLeaderId = Boolean.TRUE.equals(project.getIsAuthInheritanceDetached())
                ? project.getModuleLeaderId() : targetWorkstream.getModuleLeaderId();
        Long nextControllerId = Boolean.TRUE.equals(project.getIsAuthInheritanceDetached())
                ? project.getModuleControllerId() : targetWorkstream.getModuleControllerId();
        Long nextCoachId = Boolean.TRUE.equals(project.getIsAuthInheritanceDetached())
                ? project.getBoardCoachId() : targetWorkstream.getBoardCoachId();

        boolean staffingChanged = hasAnyStaffingChanged(
                project.getPmoId(), project.getModuleLeaderId(),
                project.getModuleControllerId(), project.getBoardCoachId(),
                nextPmoId, nextLeaderId, nextControllerId, nextCoachId);

        // self update는 변경이 있을 때만 수행하지만,
        // subtree는 하위 inherited 노드 정규화를 위해 항상 다시 sync 한다.
        if (staffingChanged) {
            project.changeStaffing(nextPmoId, nextLeaderId, nextControllerId, nextCoachId,
                    project.getIsAuthInheritanceDetached(), updId, updDtm);
        }
        nodeStaffingSubtreeUseCase.syncStaffingToSubtree(
                buildInheritedSubtreeContext(
                        NodeType.PROJECT,
                        project.getId(),
                        project.getNodeBusinessId(),
                        nextPmoId,
                        nextLeaderId,
                        nextControllerId,
                        nextCoachId,
                        updId,
                        updDtm));
    }

    private void syncMovedInitiativeStaffing(NodeInitiative initiative, Long parentPmoId, Long parentLeaderId,
            Long parentControllerId, Long parentCoachId, String updId, LocalDateTime updDtm) {
        // initiative는 부모가 workstream 또는 project일 수 있지만,
        // 이동 후에는 전달받은 새 부모 staffing을 기준으로 동일한 정책을 적용한다.
        Long nextPmoId = Boolean.TRUE.equals(initiative.getIsAuthInheritanceDetached())
                ? initiative.getPmoId() : parentPmoId;
        Long nextLeaderId = Boolean.TRUE.equals(initiative.getIsAuthInheritanceDetached())
                ? initiative.getModuleLeaderId() : parentLeaderId;
        Long nextControllerId = Boolean.TRUE.equals(initiative.getIsAuthInheritanceDetached())
                ? initiative.getModuleControllerId() : parentControllerId;
        Long nextCoachId = Boolean.TRUE.equals(initiative.getIsAuthInheritanceDetached())
                ? initiative.getBoardCoachId() : parentCoachId;

        boolean staffingChanged = hasAnyStaffingChanged(
                initiative.getPmoId(), initiative.getModuleLeaderId(),
                initiative.getModuleControllerId(), initiative.getBoardCoachId(),
                nextPmoId, nextLeaderId, nextControllerId, nextCoachId);

        // 자기 자신 변경과 하위 subtree 정규화는 분리해서 본다.
        if (staffingChanged) {
            initiative.changeStaffing(nextPmoId, nextLeaderId, nextControllerId, nextCoachId,
                    initiative.getIsAuthInheritanceDetached(), updId, updDtm);
        }
        nodeStaffingSubtreeUseCase.syncStaffingToSubtree(
                buildInheritedSubtreeContext(
                        NodeType.INITIATIVE,
                        initiative.getId(),
                        initiative.getNodeBusinessId(),
                        nextPmoId,
                        nextLeaderId,
                        nextControllerId,
                        nextCoachId,
                        updId,
                        updDtm));
    }

    private NodeStaffingSubtreeContext buildInheritedSubtreeContext(
            NodeType anchorType,
            Long anchorId,
            Long businessId,
            Long pmoId,
            Long leaderId,
            Long controllerId,
            Long coachId,
            String updId,
            LocalDateTime updDtm
    ) {
        // 이동 시 subtree sync는 "변경된 필드만" 전파하는 게 아니라
        // 상속 노드 staffing 4명 전체를 부모 기준으로 다시 맞추는 정책을 사용한다.
        // 그래서 update 플래그도 4개 모두 true로 채워서 넘긴다.
        return new NodeStaffingSubtreeContext(
                anchorType,
                anchorId,
                businessId,
                true,
                true,
                true,
                true,
                pmoId,
                leaderId,
                controllerId,
                coachId,
                updId,
                updDtm
        );
    }

    private boolean hasAnyStaffingChanged(
            Long beforePmoId,
            Long beforeLeaderId,
            Long beforeControllerId,
            Long beforeCoachId,
            Long afterPmoId,
            Long afterLeaderId,
            Long afterControllerId,
            Long afterCoachId
    ) {
        // 자기 자신의 staffing이 실제로 달라졌는지 판단하는 용도이다.
        // subtree sync 여부와는 별개로, 불필요한 self update를 막기 위해 사용한다.
        return !Objects.equals(beforePmoId, afterPmoId)
                || !Objects.equals(beforeLeaderId, afterLeaderId)
                || !Objects.equals(beforeControllerId, afterControllerId)
                || !Objects.equals(beforeCoachId, afterCoachId);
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
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    private User resolveUser(Long userId) {
        return userExistenceUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MOVE_USER_NOT_FOUND));
    }

}
