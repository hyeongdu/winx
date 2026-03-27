package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingUpdateUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.port.NodeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUpdatePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureImpactQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStaffingUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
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
public class NodeStaffingUpdateService implements NodeStaffingUpdateUseCase {

    private final NodeStaffingUpdatePort nodeStaffingUpdatePort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final CandidateQueryUseCase candidateQueryUseCase;
    private final MeasureStaffingUseCase measureStaffingUseCase;

    @Override
    public void updateStaffing(NodeStaffingUpdateCommand command) {
        validateStaffing(command);

        Long userId = resolveUserId();
        User user = resolveUser(userId);

        String updId = String.valueOf(userId);
        LocalDateTime updDtm = AppClock.nowDateTime();

        
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검증으로 변경

        switch (command.getType()) {
            case MODULE -> updateModule(command, user, userId, updId, updDtm);
            case WORKSTREAM -> updateWorkstream(command, user, userId, updId, updDtm);
            case PROJECT -> updateProject(command, user, userId, updId, updDtm);
            case INITIATIVE -> updateInitiative(command, user, userId, updId, updDtm);
            case MEASURE -> updateMeasure(command, user, userId);
            default -> throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    private void updateModule(NodeStaffingUpdateCommand command, User user, Long userId,
            String updId, LocalDateTime updDtm) {
        NodeModule module = nodeStaffingUpdatePort.findModuleById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(module.getIsTmp());
        Long businessId = requireBusinessId(module.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);
        validateStaffingRoles(command, businessId);
        
        module.changeStaffing(command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                updId,
                updDtm);
    }

    private void updateWorkstream(NodeStaffingUpdateCommand command, User user, Long userId,
            String updId, LocalDateTime updDtm) {
        NodeWorkstream workstream = nodeStaffingUpdatePort.findWorkstreamById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(workstream.getIsTmp());
        Long businessId = requireBusinessId(workstream.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);
        validateStaffingRoles(command, businessId);

        workstream.changeStaffing(command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                updId,
                updDtm);
    }

    private void updateProject(NodeStaffingUpdateCommand command, User user, Long userId,
            String updId, LocalDateTime updDtm) {
        NodeProject project = nodeStaffingUpdatePort.findProjectById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(project.getIsTmp());
        Long businessId = requireBusinessId(project.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);
        validateStaffingRoles(command, businessId);

        project.changeStaffing(command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                updId,
                updDtm);
    }

    private void updateInitiative(NodeStaffingUpdateCommand command, User user, Long userId,
            String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeStaffingUpdatePort.findInitiativeById(command.getNodeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        validateTmpNotAllowed(initiative.getIsTmp());
        Long businessId = requireBusinessId(initiative.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);
        validatePermission(user, userId, businessId);
        validateStaffingRoles(command, businessId);
        initiative.changeStaffing(command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                updId,
                updDtm);
    }

    private void updateMeasure(NodeStaffingUpdateCommand command, User user, Long userId) {
        validatePermission(user, userId, command.getBusinessId());
        validateStaffingRoles(command, command.getBusinessId());

        measureStaffingUseCase.updateStaffing(
                command.getNodeId(),
                command.getBusinessId(),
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

    private void validatePermission(User user, Long userId, Long businessId) {
        if (userBusinessRoleQueryUseCase.isSystemAdmin(userId)) {
            return;
        }
        // TODO: Spring Security 적용 시 @PreAuthorize 기반 권한 검증으로 변경
        String roleCode = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId)
                .orElse(null);
        Role role = Role.fromCode(roleCode);
        if (role == null || !hasAtLeastRole(role.getLevel(), Role.PMO.getLevel())) {
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_UNAUTHORIZED);
        }
    }

    // 담당자 ID가 해당 사업에서 역할을 수행 가능한지(role 권한 조건) 검증
    private void validateStaffingRoles(NodeStaffingUpdateCommand command, Long businessId) {
        validateEligibleStaffingUser(command.getPmoId(), businessId, CandidateType.PMO);
        validateEligibleStaffingUser(command.getModuleLeaderId(), businessId, CandidateType.MODULE_LEADER);
        validateEligibleStaffingUser(command.getModuleControllerId(), businessId, CandidateType.MODULE_CONTROLLER);
        validateEligibleStaffingUser(command.getBoardCoachId(), businessId, CandidateType.BOARD_COACH);
    }

    private void validateEligibleStaffingUser(Long userId, Long businessId, CandidateType candidateType) {
        if (!candidateQueryUseCase.isEligibleForStaffing(userId, businessId, candidateType)) {
            throw new CustomApiException(BaseErrorCode.ACCESS_DENIED);
        }
    }

    private boolean hasAtLeastRole(int userLevel, int minLevel) {
        return userLevel >= minLevel;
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
}
