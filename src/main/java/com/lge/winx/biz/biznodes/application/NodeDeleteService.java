package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteCommand;
import com.lge.winx.biz.biznodes.application.port.NodeDeleteUseCase;
import com.lge.winx.biz.biznodes.domain.NodeDeleteTableCode;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistory;
import com.lge.winx.biz.biznodes.persistence.entity.NodeDeleteHistoryDetail;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteHistoryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureDeleteUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NodeDeleteService implements NodeDeleteUseCase {

    private final NodeDeleteQueryPort nodeDeleteQueryPort;
    private final NodeDeleteHistoryPort nodeDeleteHistoryPort;
    private final MeasureDeleteUseCase measureDeleteUseCase;
    private final UserExistenceUseCase userExistenceUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Override
    public void delete(NodeDeleteCommand command) {
        Long userId = resolveUserId();
        User user = resolveUser(userId);
        validatePermission(user, userId, command.getBusinessId());

        String regId = String.valueOf(userId);
        LocalDateTime now = AppClock.nowDateTime();

        if (log.isInfoEnabled()) {
            log.info("===> [NodeDelete] requestType={}, requestId={}, businessId={}",
                    command.getType(), command.getId(), command.getBusinessId());
        }

        DeleteResult result = switch (command.getType()) {
            case FOLDER -> deleteFolder(command, regId, now);
            case MODULE -> deleteModule(command, regId, now);
            case WORKSTREAM -> deleteWorkstream(command, regId, now);
            case PROJECT -> deleteProject(command, regId, now);
            case INITIATIVE -> deleteInitiative(command, regId, now);
            case MEASURE -> deleteMeasure(command);
            default -> throw new CustomApiException(BaseErrorCode.NODE_DELETE_UNSUPPORTED_TYPE);
        };

        NodeDeleteHistory saved = nodeDeleteHistoryPort.saveHistory(
                NodeDeleteHistory.create(command.getBusinessId(), regId, now));

        List<NodeDeleteHistoryDetail> details = new ArrayList<>();
        for (DeleteTarget target : result.targets) {
            details.add(NodeDeleteHistoryDetail.create(
                    saved.getId(),
                    NodeDeleteTableCode.from(target.type).code(),
                    target.id,
                    regId,
                    now));
        }
        nodeDeleteHistoryPort.saveDetails(details);

        if (log.isInfoEnabled()) {
            String targetSummary = result.targets.stream()
                    .map(target -> target.type + ":" + target.id)
                    .toList()
                    .toString();
            log.info("===> [NodeDelete] historyId={}, requestType={}, requestId={}, businessId={}, targets={}",
                    saved.getId(), command.getType(), command.getId(), command.getBusinessId(), targetSummary);
        }
    }

    private DeleteResult deleteFolder(NodeDeleteCommand command, String updId, LocalDateTime updDtm) {
        NodeFolder folder = nodeDeleteQueryPort.findFolderById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_DELETE_NOT_FOUND));
        requireActiveAndBusiness(folder, command.getBusinessId());

        // 하위 노드 ID만 조회하여 벌크 비활성화 처리 (엔티티 로딩 최소화)
        List<Long> moduleIds = nodeDeleteQueryPort.findModuleIdsByFolderId(folder.getId());
        List<Long> workstreamIds = List.of();
        List<Long> projectIds = List.of();
        Set<Long> initiativeIds = Set.of();
        if (!moduleIds.isEmpty()) {
            workstreamIds = nodeDeleteQueryPort.findWorkstreamIdsByModuleIds(moduleIds);
            if (!workstreamIds.isEmpty()) {
                projectIds = nodeDeleteQueryPort.findProjectIdsByWorkstreamIds(workstreamIds);
                initiativeIds = collectInitiativeIds(projectIds, workstreamIds);
            } else {
                initiativeIds = collectInitiativeIds(List.of(), List.of());
            }
        }
        // 하위에 활성 Measure가 있으면 삭제 불가
        validateNoActiveMeasures(new ArrayList<>(initiativeIds));

        List<DeleteTarget> targets = new ArrayList<>();
        deactivateInitiatives(initiativeIds, updId, updDtm, targets);
        deactivateProjects(projectIds, updId, updDtm, targets);
        deactivateWorkstreams(workstreamIds, updId, updDtm, targets);
        deactivateModules(moduleIds, updId, updDtm, targets);
        folder.deactivate(updId, updDtm);
        targets.add(new DeleteTarget(NodeType.FOLDER, folder.getId()));
        return new DeleteResult(targets);
    }

    private DeleteResult deleteModule(NodeDeleteCommand command, String updId, LocalDateTime updDtm) {
        NodeModule module = nodeDeleteQueryPort.findModuleById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_DELETE_NOT_FOUND));
        requireActiveAndBusiness(module, command.getBusinessId());

        // 하위 노드 ID만 조회하여 벌크 비활성화 처리 (엔티티 로딩 최소화)
        List<Long> workstreamIds = nodeDeleteQueryPort.findWorkstreamIdsByModuleIds(List.of(module.getId()));
        List<Long> projectIds = List.of();
        Set<Long> initiativeIds = Set.of();
        if (!workstreamIds.isEmpty()) {
            projectIds = nodeDeleteQueryPort.findProjectIdsByWorkstreamIds(workstreamIds);
            initiativeIds = collectInitiativeIds(projectIds, workstreamIds);
        }
        // 하위에 활성 Measure가 있으면 삭제 불가
        validateNoActiveMeasures(new ArrayList<>(initiativeIds));

        List<DeleteTarget> targets = new ArrayList<>();
        deactivateInitiatives(initiativeIds, updId, updDtm, targets);
        deactivateProjects(projectIds, updId, updDtm, targets);
        deactivateWorkstreams(workstreamIds, updId, updDtm, targets);
        module.deactivate(updId, updDtm);
        targets.add(new DeleteTarget(NodeType.MODULE, module.getId()));
        return new DeleteResult(targets);
    }

    private DeleteResult deleteWorkstream(NodeDeleteCommand command, String updId, LocalDateTime updDtm) {
        NodeWorkstream workstream = nodeDeleteQueryPort.findWorkstreamById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_DELETE_NOT_FOUND));
        requireActiveAndBusiness(workstream, command.getBusinessId());

        // 하위 노드 ID만 조회하여 벌크 비활성화 처리 (엔티티 로딩 최소화)
        List<Long> projectIds = nodeDeleteQueryPort.findProjectIdsByWorkstreamIds(List.of(workstream.getId()));
        Set<Long> initiativeIds = collectInitiativeIds(projectIds, List.of(workstream.getId()));
        // 하위에 활성 Measure가 있으면 삭제 불가
        validateNoActiveMeasures(new ArrayList<>(initiativeIds));

        List<DeleteTarget> targets = new ArrayList<>();
        deactivateInitiatives(initiativeIds, updId, updDtm, targets);
        deactivateProjects(projectIds, updId, updDtm, targets);
        workstream.deactivate(updId, updDtm);
        targets.add(new DeleteTarget(NodeType.WORKSTREAM, workstream.getId()));
        return new DeleteResult(targets);
    }

    private DeleteResult deleteProject(NodeDeleteCommand command, String updId, LocalDateTime updDtm) {
        NodeProject project = nodeDeleteQueryPort.findProjectById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_DELETE_NOT_FOUND));
        requireActiveAndBusiness(project, command.getBusinessId());

        // 하위에 활성 Measure가 있으면 삭제 불가
        List<Long> initiativeIds = nodeDeleteQueryPort.findInitiativeIdsByProjectIds(List.of(project.getId()));
        validateNoActiveMeasures(initiativeIds);

        List<DeleteTarget> targets = new ArrayList<>();
        deactivateInitiatives(new LinkedHashSet<>(initiativeIds), updId, updDtm, targets);
        project.deactivate(updId, updDtm);
        targets.add(new DeleteTarget(NodeType.PROJECT, project.getId()));
        return new DeleteResult(targets);
    }

    private DeleteResult deleteInitiative(NodeDeleteCommand command, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeDeleteQueryPort.findInitiativeById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_DELETE_NOT_FOUND));
        requireActiveAndBusiness(initiative, command.getBusinessId());

        // 하위에 활성 Measure가 있으면 삭제 불가
        validateNoActiveMeasures(List.of(initiative.getId()));

        List<DeleteTarget> targets = new ArrayList<>();
        initiative.deactivate(updId, updDtm);
        targets.add(new DeleteTarget(NodeType.INITIATIVE, initiative.getId()));
        return new DeleteResult(targets);
    }

    private DeleteResult deleteMeasure(NodeDeleteCommand command) {
        measureDeleteUseCase.delete(command.getBusinessId(), command.getId());
        List<DeleteTarget> targets = List.of(new DeleteTarget(NodeType.MEASURE, command.getId()));
        return new DeleteResult(targets);
    }

    private void validateNoActiveMeasures(List<Long> initiativeIds) {
        if (initiativeIds == null || initiativeIds.isEmpty()) {
            return;
        }
        if (nodeDeleteQueryPort.existsActiveMeasuresByInitiativeIds(initiativeIds)) {
            throw new CustomApiException(BaseErrorCode.NODE_DELETE_HAS_MEASURE);
        }
    }

    private Set<Long> collectInitiativeIds(List<Long> projectIds, List<Long> workstreamIds) {
        Set<Long> ids = new LinkedHashSet<>();
        if (projectIds != null && !projectIds.isEmpty()) {
            ids.addAll(nodeDeleteQueryPort.findInitiativeIdsByProjectIds(projectIds));
        }
        if (workstreamIds != null && !workstreamIds.isEmpty()) {
            ids.addAll(nodeDeleteQueryPort.findInitiativeIdsByWorkstreamIds(workstreamIds));
        }
        return ids;
    }

    private void deactivateModules(List<Long> moduleIds, String updId, LocalDateTime updDtm,
            List<DeleteTarget> targets) {
        if (moduleIds == null || moduleIds.isEmpty()) {
            return;
        }
        nodeDeleteQueryPort.deactivateModulesByIds(moduleIds, updId, updDtm);
        addTargets(NodeType.MODULE, moduleIds, targets);
    }

    private void deactivateWorkstreams(List<Long> workstreamIds, String updId, LocalDateTime updDtm,
            List<DeleteTarget> targets) {
        if (workstreamIds == null || workstreamIds.isEmpty()) {
            return;
        }
        nodeDeleteQueryPort.deactivateWorkstreamsByIds(workstreamIds, updId, updDtm);
        addTargets(NodeType.WORKSTREAM, workstreamIds, targets);
    }

    private void deactivateProjects(List<Long> projectIds, String updId, LocalDateTime updDtm,
            List<DeleteTarget> targets) {
        if (projectIds == null || projectIds.isEmpty()) {
            return;
        }
        nodeDeleteQueryPort.deactivateProjectsByIds(projectIds, updId, updDtm);
        addTargets(NodeType.PROJECT, projectIds, targets);
    }

    private void deactivateInitiatives(Set<Long> initiativeIds, String updId, LocalDateTime updDtm,
            List<DeleteTarget> targets) {
        if (initiativeIds == null || initiativeIds.isEmpty()) {
            return;
        }
        nodeDeleteQueryPort.deactivateInitiativesByIds(new ArrayList<>(initiativeIds), updId, updDtm);
        addTargets(NodeType.INITIATIVE, initiativeIds, targets);
    }

    private void addTargets(NodeType type, Iterable<Long> ids, List<DeleteTarget> targets) {
        if (ids == null) {
            return;
        }
        for (Long id : ids) {
            targets.add(new DeleteTarget(type, id));
        }
    }

    private void validateBusinessMatch(Long requestBusinessId, Long resolvedBusinessId) {
        if (requestBusinessId == null || !requestBusinessId.equals(resolvedBusinessId)) {
            throw new CustomApiException(BaseErrorCode.NODE_DELETE_BUSINESS_MISMATCH);
        }
    }

    private void validateActive(Boolean isActive) {
        if (!Boolean.TRUE.equals(isActive)) {
            throw new CustomApiException(BaseErrorCode.NODE_DELETE_ALREADY_DELETED);
        }
    }

    private void requireActiveAndBusiness(NodeFolder folder, Long requestBusinessId) {
        validateActive(folder.getIsActive());
        validateBusinessMatch(requestBusinessId, folder.getNodeBusinessId());
    }

    private void requireActiveAndBusiness(NodeModule module, Long requestBusinessId) {
        validateActive(module.getIsActive());
        validateBusinessMatch(requestBusinessId, module.getNodeBusinessId());
    }

    private void requireActiveAndBusiness(NodeWorkstream workstream, Long requestBusinessId) {
        validateActive(workstream.getIsActive());
        validateBusinessMatch(requestBusinessId, workstream.getNodeBusinessId());
    }

    private void requireActiveAndBusiness(NodeProject project, Long requestBusinessId) {
        validateActive(project.getIsActive());
        validateBusinessMatch(requestBusinessId, project.getNodeBusinessId());
    }

    private void requireActiveAndBusiness(NodeInitiative initiative, Long requestBusinessId) {
        validateActive(initiative.getIsActive());
        validateBusinessMatch(requestBusinessId, initiative.getNodeBusinessId());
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
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검증으로 변경
        String roleCode = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId).orElse(null);
        Role role = Role.fromCode(roleCode);
        if (role != Role.PMO) {
            throw new CustomApiException(BaseErrorCode.NODE_DELETE_UNAUTHORIZED);
        }
    }

    private record DeleteTarget(NodeType type, Long id) {
    }

    private record DeleteResult(List<DeleteTarget> targets) {
    }
}
