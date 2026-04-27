package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingSubtreeContext;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingSubtreeUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingUpdateUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUpdatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStaffingUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeStaffingUpdateService implements NodeStaffingUpdateUseCase {

    private final NodeStaffingUpdatePort nodeStaffingUpdatePort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final CandidateQueryUseCase candidateQueryUseCase;
    private final MeasureStaffingUseCase measureStaffingUseCase;
    private final NodeStaffingSubtreeUseCase nodeStaffingSubtreeUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_EDIT_STAFFING')")
    public void updateStaffing(NodeStaffingUpdateCommand command) {
        validateStaffing(command);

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
            case BUSINESS, FOLDER -> throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    private void updateModule(NodeStaffingUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeModule module = nodeStaffingUpdatePort.findModuleById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(module.getIsTmp());
        Long businessId = requireBusinessId(module.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validateStaffingRoles(command, businessId);

        boolean[] changed = changedFlags(module.getPmoId(), module.getModuleLeaderId(),
                module.getModuleControllerId(), module.getBoardCoachId(), command);
        module.changeStaffing(command.getPmoId(), command.getModuleLeaderId(),
                command.getModuleControllerId(), command.getBoardCoachId(), updId, updDtm);
        runStaffingSubtreeSync(command, changed, updId, updDtm);
    }

    private void updateWorkstream(NodeStaffingUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeWorkstream workstream = nodeStaffingUpdatePort.findWorkstreamById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(workstream.getIsTmp());
        Long businessId = requireBusinessId(workstream.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validateStaffingRoles(command, businessId);

        boolean[] changed = changedFlags(workstream.getPmoId(), workstream.getModuleLeaderId(),
                workstream.getModuleControllerId(), workstream.getBoardCoachId(), command);
        // 요청값 기준으로 권한 상속 해제 여부와 staffing을 함께 저장한다.
        workstream.changeStaffing(command.getPmoId(), command.getModuleLeaderId(),
                command.getModuleControllerId(), command.getBoardCoachId(),
                command.getIsAuthInheritanceDetached(), updId, updDtm);
        runStaffingSubtreeSync(command, changed, updId, updDtm);
    }

    private void updateProject(NodeStaffingUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeProject project = nodeStaffingUpdatePort.findProjectById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(project.getIsTmp());
        Long businessId = requireBusinessId(project.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validateStaffingRoles(command, businessId);

        boolean[] changed = changedFlags(project.getPmoId(), project.getModuleLeaderId(),
                project.getModuleControllerId(), project.getBoardCoachId(), command);
        // 요청값 기준으로 권한 상속 해제 여부와 staffing을 함께 저장한다.
        project.changeStaffing(command.getPmoId(), command.getModuleLeaderId(),
                command.getModuleControllerId(), command.getBoardCoachId(),
                command.getIsAuthInheritanceDetached(), updId, updDtm);
        runStaffingSubtreeSync(command, changed, updId, updDtm);
    }

    private void updateInitiative(NodeStaffingUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeStaffingUpdatePort.findInitiativeById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(initiative.getIsTmp());
        Long businessId = requireBusinessId(initiative.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validateStaffingRoles(command, businessId);

        boolean[] changed = changedFlags(initiative.getPmoId(), initiative.getModuleLeaderId(),
                initiative.getModuleControllerId(), initiative.getBoardCoachId(), command);
        // 요청값 기준으로 권한 상속 해제 여부와 staffing을 함께 저장한다.
        initiative.changeStaffing(command.getPmoId(), command.getModuleLeaderId(),
                command.getModuleControllerId(), command.getBoardCoachId(),
                command.getIsAuthInheritanceDetached(), updId, updDtm);
        runStaffingSubtreeSync(command, changed, updId, updDtm);
    }

    private void updateMeasure(NodeStaffingUpdateCommand command) {
        validateStaffingRoles(command, command.getBusinessId());

        measureStaffingUseCase.updateStaffing(
                command.getNodeId(),
                command.getBusinessId(),
                command.getIsAuthInheritanceDetached(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId());
    }

    private void validateStaffing(NodeStaffingUpdateCommand command) {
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

    private void validateStaffingRoles(NodeStaffingUpdateCommand command, Long businessId) {
        validateEligibleStaffingUser(command.getPmoId(), businessId, CandidateType.PMO);
        validateEligibleStaffingUser(command.getModuleLeaderId(), businessId, CandidateType.MODULE_LEADER);
        validateEligibleStaffingUser(command.getModuleControllerId(), businessId, CandidateType.MODULE_CONTROLLER);
        validateEligibleStaffingUser(command.getBoardCoachId(), businessId, CandidateType.BOARD_COACH);
    }

    private void validateEligibleStaffingUser(Long userId, Long businessId, CandidateType candidateType) {
        if (!candidateQueryUseCase.isEligibleForStaffing(userId, businessId, candidateType)) {
            throw new CustomApiException(BaseErrorCode.NODE_STAFFING_CANDIDATE_NOT_ELIGIBLE);
        }
    }

    private void validateTmpNotAllowed(Boolean isTmp) {
        if (Boolean.TRUE.equals(isTmp)) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_TMP_NOT_ALLOWED);
        }
    }

    private Long requireBusinessId(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_BUSINESS_NOT_FOUND);
        }
        return businessId;
    }

    /** [pmo, leader, controller, coach] 순서로 변경 여부 반환 */
    private boolean[] changedFlags(Long oldPmo, Long oldLeader, Long oldController, Long oldCoach,
            NodeStaffingUpdateCommand command) {
        return new boolean[]{
                !Objects.equals(oldPmo, command.getPmoId()),
                !Objects.equals(oldLeader, command.getModuleLeaderId()),
                !Objects.equals(oldController, command.getModuleControllerId()),
                !Objects.equals(oldCoach, command.getBoardCoachId())
        };
    }

    private void runStaffingSubtreeSync(NodeStaffingUpdateCommand command, boolean[] changed,
            String updId, LocalDateTime updDtm) {
        NodeStaffingSubtreeContext ctx = new NodeStaffingSubtreeContext(
                command.getType(),
                command.getNodeId(),
                command.getBusinessId(),
                changed[0],
                changed[1],
                changed[2],
                changed[3],
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                updId,
                updDtm);
        if (ctx.hasAnyUpdate()) {
            nodeStaffingSubtreeUseCase.syncStaffingToSubtree(ctx);
        }
    }
}
