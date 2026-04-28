package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingChangeDecision;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingSubtreeContext;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.RequestedStaffing;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingSubtreeUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingUpdateUseCase;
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
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NodeStaffingUpdateService implements NodeStaffingUpdateUseCase {

    private final NodeStaffingUpdatePort nodeStaffingUpdatePort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final NodeStaffingPolicyValidator nodeStaffingPolicyValidator;
    private final MeasureStaffingUseCase measureStaffingUseCase;
    private final NodeStaffingSubtreeUseCase nodeStaffingSubtreeUseCase;

    public NodeStaffingUpdateService(
            NodeStaffingUpdatePort nodeStaffingUpdatePort,
            UserExistenceUseCase userExistenceUseCase,
            NodeStaffingPolicyValidator nodeStaffingPolicyValidator,
            MeasureStaffingUseCase measureStaffingUseCase,
            @Qualifier("cascadingNodeStaffingSubtreeService")
            NodeStaffingSubtreeUseCase nodeStaffingSubtreeUseCase
    ) {
        this.nodeStaffingUpdatePort = nodeStaffingUpdatePort;
        this.userExistenceUseCase = userExistenceUseCase;
        this.nodeStaffingPolicyValidator = nodeStaffingPolicyValidator;
        this.measureStaffingUseCase = measureStaffingUseCase;
        this.nodeStaffingSubtreeUseCase = nodeStaffingSubtreeUseCase;
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_EDIT_STAFFING')")
    public void updateStaffing(NodeStaffingUpdateCommand command) {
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

        RequestedStaffing requested = RequestedStaffing.from(command);
        nodeStaffingPolicyValidator.validateRequired(requested);
        NodeStaffingChangeDecision decision = nodeStaffingPolicyValidator.prepareForUpdate(
                module.getPmoId(),
                module.getModuleLeaderId(),
                module.getModuleControllerId(),
                module.getBoardCoachId(),
                null,
                requested,
                businessId
        );
        if (decision.isNoOp()) {
            return;
        }

        // module은 detached 개념이 없어서 staffing 변경 여부만 검증하고 저장한다.
        module.changeStaffing(command.getPmoId(), command.getModuleLeaderId(),
                command.getModuleControllerId(), command.getBoardCoachId(), updId, updDtm);
        runStaffingSubtreeSync(command, decision, updId, updDtm);
    }

    private void updateWorkstream(NodeStaffingUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeWorkstream workstream = nodeStaffingUpdatePort.findWorkstreamById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(workstream.getIsTmp());
        Long businessId = requireBusinessId(workstream.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        RequestedStaffing requested = RequestedStaffing.from(command);
        nodeStaffingPolicyValidator.validateRequired(requested);
        nodeStaffingPolicyValidator.validateDetachedRequired(command.getIsAuthInheritanceDetached());
        NodeStaffingChangeDecision decision = nodeStaffingPolicyValidator.prepareForUpdate(
                workstream.getPmoId(),
                workstream.getModuleLeaderId(),
                workstream.getModuleControllerId(),
                workstream.getBoardCoachId(),
                workstream.getIsAuthInheritanceDetached(),
                requested,
                businessId
        );
        if (decision.isNoOp()) {
            return;
        }

        // 요청값 기준으로 권한 상속 해제 여부와 staffing을 함께 저장한다.
        workstream.changeStaffing(command.getPmoId(), command.getModuleLeaderId(),
                command.getModuleControllerId(), command.getBoardCoachId(),
                command.getIsAuthInheritanceDetached(), updId, updDtm);
        if (decision.staffingChanged()) {
            runStaffingSubtreeSync(command, decision, updId, updDtm);
        }
    }

    private void updateProject(NodeStaffingUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeProject project = nodeStaffingUpdatePort.findProjectById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(project.getIsTmp());
        Long businessId = requireBusinessId(project.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        RequestedStaffing requested = RequestedStaffing.from(command);
        nodeStaffingPolicyValidator.validateRequired(requested);
        nodeStaffingPolicyValidator.validateDetachedRequired(command.getIsAuthInheritanceDetached());
        NodeStaffingChangeDecision decision = nodeStaffingPolicyValidator.prepareForUpdate(
                project.getPmoId(),
                project.getModuleLeaderId(),
                project.getModuleControllerId(),
                project.getBoardCoachId(),
                project.getIsAuthInheritanceDetached(),
                requested,
                businessId
        );
        if (decision.isNoOp()) {
            return;
        }

        // 요청값 기준으로 권한 상속 해제 여부와 staffing을 함께 저장한다.
        project.changeStaffing(command.getPmoId(), command.getModuleLeaderId(),
                command.getModuleControllerId(), command.getBoardCoachId(),
                command.getIsAuthInheritanceDetached(), updId, updDtm);
        if (decision.staffingChanged()) {
            runStaffingSubtreeSync(command, decision, updId, updDtm);
        }
    }

    private void updateInitiative(NodeStaffingUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeStaffingUpdatePort.findInitiativeById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(initiative.getIsTmp());
        Long businessId = requireBusinessId(initiative.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        RequestedStaffing requested = RequestedStaffing.from(command);
        nodeStaffingPolicyValidator.validateRequired(requested);
        nodeStaffingPolicyValidator.validateDetachedRequired(command.getIsAuthInheritanceDetached());
        NodeStaffingChangeDecision decision = nodeStaffingPolicyValidator.prepareForUpdate(
                initiative.getPmoId(),
                initiative.getModuleLeaderId(),
                initiative.getModuleControllerId(),
                initiative.getBoardCoachId(),
                initiative.getIsAuthInheritanceDetached(),
                requested,
                businessId
        );
        if (decision.isNoOp()) {
            return;
        }

        // 요청값 기준으로 권한 상속 해제 여부와 staffing을 함께 저장한다.
        initiative.changeStaffing(command.getPmoId(), command.getModuleLeaderId(),
                command.getModuleControllerId(), command.getBoardCoachId(),
                command.getIsAuthInheritanceDetached(), updId, updDtm);
        if (decision.staffingChanged()) {
            runStaffingSubtreeSync(command, decision, updId, updDtm);
        }
    }

    private void updateMeasure(NodeStaffingUpdateCommand command) {
        // measure는 별도 서비스 경로를 통해 같은 staffing 정책을 적용한다.
        measureStaffingUseCase.updateStaffing(
                command.getNodeId(),
                command.getBusinessId(),
                command.getIsAuthInheritanceDetached(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId());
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

    private void runStaffingSubtreeSync(NodeStaffingUpdateCommand command, NodeStaffingChangeDecision decision,
            String updId, LocalDateTime updDtm) {
        // 실제로 변경된 역할만 하위 노드에 전파하도록 변경 결과를 subtree context에 담는다.
        NodeStaffingSubtreeContext ctx = new NodeStaffingSubtreeContext(
                command.getType(),
                command.getNodeId(),
                command.getBusinessId(),
                decision.pmoChanged(),
                decision.moduleLeaderChanged(),
                decision.moduleControllerChanged(),
                decision.boardCoachChanged(),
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
