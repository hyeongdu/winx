package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeRestoreCommand;
import com.lge.winx.biz.biznodes.application.port.NodeRestoreUseCase;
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
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureRestoreUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NodeRestoreService implements NodeRestoreUseCase {

    private final NodeDeleteQueryPort nodeDeleteQueryPort;
    private final NodeDeleteHistoryPort nodeDeleteHistoryPort;
    private final MeasureRestoreUseCase measureRestoreUseCase;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;

    @Override
    public void restore(NodeRestoreCommand command) {
        Long userId = resolveUserId();
        User user = resolveUser(userId);
        validatePermission(user, userId, command.getBusinessId());

        List<Long> historyIds = command.getHistoryIds();
        List<NodeDeleteHistory> histories = new ArrayList<>();
        List<NodeDeleteHistoryDetail> details = new ArrayList<>();
        for (Long historyId : historyIds) {
            NodeDeleteHistory history = nodeDeleteHistoryPort.findHistoryById(historyId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_RESTORE_NOT_FOUND));
            if (!command.getBusinessId().equals(history.getNodeBusinessId())) {
                throw new CustomApiException(BaseErrorCode.NODE_RESTORE_BUSINESS_MISMATCH);
            }
            List<NodeDeleteHistoryDetail> historyDetails = nodeDeleteHistoryPort.findDetailsByHistoryId(historyId);
            if (historyDetails == null || historyDetails.isEmpty()) {
                throw new CustomApiException(BaseErrorCode.NODE_RESTORE_NOT_FOUND);
            }
            histories.add(history);
            details.addAll(historyDetails);
        }

        String updId = String.valueOf(userId);
        LocalDateTime now = AppClock.nowDateTime();
        RestoreContext ctx = new RestoreContext(nodeDeleteQueryPort, updId, now);

        // historyId별 detail을 합치면 중복이 생길 수 있으므로 (tableCode + nodeId) 기준으로 제거
        Map<String, NodeDeleteHistoryDetail> uniqueDetails = new LinkedHashMap<>();
        for (NodeDeleteHistoryDetail detail : details) {
            String key = detail.getNodeDeleteTableCode() + ":" + detail.getNodeRefId();
            uniqueDetails.putIfAbsent(key, detail);
        }

        for (NodeDeleteHistoryDetail detail : uniqueDetails.values()) {
            NodeType type = NodeDeleteTableCode.fromCode(detail.getNodeDeleteTableCode()).type();
            Long nodeId = detail.getNodeRefId();
            switch (type) {
                case FOLDER -> restoreFolder(command.getBusinessId(), nodeId, ctx);
                case MODULE -> restoreModule(command.getBusinessId(), nodeId, ctx);
                case WORKSTREAM -> restoreWorkstream(command.getBusinessId(), nodeId, ctx);
                case PROJECT -> restoreProject(command.getBusinessId(), nodeId, ctx);
                case INITIATIVE -> restoreInitiative(command.getBusinessId(), nodeId, ctx);
                case MEASURE -> restoreMeasure(command.getBusinessId(), nodeId, ctx);
                default -> throw new CustomApiException(BaseErrorCode.NODE_RESTORE_UNSUPPORTED_TYPE);
            }
        }

        // 선택 복구는 history 단위로 처리되므로, 선택된 history만 롤백 처리로 변경
        for (NodeDeleteHistory history : histories) {
            if (!Boolean.TRUE.equals(history.getIsRollback())) {
                history.markRollback(updId, now);
            }
        }

        if (log.isInfoEnabled()) {
            log.info("===> [NodeRestore] businessId={}, historyIds={}, targets={}",
                    command.getBusinessId(), historyIds, uniqueDetails.keySet());
        }
    }

    private void restoreFolder(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeFolder folder = ctx.getFolder(nodeId);
        validateBusinessMatch(businessId, folder.getNodeBusinessId());
        ctx.activate(folder);
    }

    private void restoreModule(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeModule module = ctx.getModule(nodeId);
        validateBusinessMatch(businessId, module.getNodeBusinessId());

        if (module.getNodeFolderId() != null) {
            if (nodeDeleteQueryPort.existsActiveModuleNameByFolderId(
                    module.getNodeFolderId(), module.getName(), nodeId)) {
                throw new CustomApiException(BaseErrorCode.NODE_RESTORE_DUPLICATE_NAME);
            }
        } else {
            if (nodeDeleteQueryPort.existsActiveModuleNameByBusinessId(
                    businessId, module.getName(), nodeId)) {
                throw new CustomApiException(BaseErrorCode.NODE_RESTORE_DUPLICATE_NAME);
            }
        }

        ctx.activateFolderIfPresent(module.getNodeFolderId());
        ctx.activate(module);
    }

    private void restoreWorkstream(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeWorkstream workstream = ctx.getWorkstream(nodeId);
        validateBusinessMatch(businessId, workstream.getNodeBusinessId());

        if (nodeDeleteQueryPort.existsActiveWorkstreamNameByModuleId(
                workstream.getNodeModuleId(), workstream.getName(), nodeId)) {
            throw new CustomApiException(BaseErrorCode.NODE_RESTORE_DUPLICATE_NAME);
        }

        NodeModule module = ctx.getModule(workstream.getNodeModuleId());
        ctx.activateFolderIfPresent(module.getNodeFolderId());
        ctx.activate(module);
        ctx.activate(workstream);
    }

    private void restoreProject(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeProject project = ctx.getProject(nodeId);
        validateBusinessMatch(businessId, project.getNodeBusinessId());

        if (nodeDeleteQueryPort.existsActiveProjectNameByWorkstreamId(
                project.getNodeWorkstreamId(), project.getName(), nodeId)) {
            throw new CustomApiException(BaseErrorCode.NODE_RESTORE_DUPLICATE_NAME);
        }

        NodeWorkstream workstream = ctx.getWorkstream(project.getNodeWorkstreamId());
        NodeModule module = ctx.getModule(workstream.getNodeModuleId());
        ctx.activateFolderIfPresent(module.getNodeFolderId());
        ctx.activate(module);
        ctx.activate(workstream);
        ctx.activate(project);
    }

    private void restoreInitiative(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeInitiative initiative = ctx.getInitiative(nodeId);
        validateBusinessMatch(businessId, initiative.getNodeBusinessId());

        if (initiative.getNodeProjectId() != null) {
            if (nodeDeleteQueryPort.existsActiveInitiativeNameByProjectId(
                    initiative.getNodeProjectId(), initiative.getName(), nodeId)) {
                throw new CustomApiException(BaseErrorCode.NODE_RESTORE_DUPLICATE_NAME);
            }
        } else if (initiative.getNodeWorkstreamId() != null) {
            if (nodeDeleteQueryPort.existsActiveInitiativeNameByWorkstreamId(
                    initiative.getNodeWorkstreamId(), initiative.getName(), nodeId)) {
                throw new CustomApiException(BaseErrorCode.NODE_RESTORE_DUPLICATE_NAME);
            }
        }

        if (initiative.getNodeProjectId() != null) {
            NodeProject project = ctx.getProject(initiative.getNodeProjectId());
            NodeWorkstream workstream = ctx.getWorkstream(project.getNodeWorkstreamId());
            NodeModule module = ctx.getModule(workstream.getNodeModuleId());
            ctx.activateFolderIfPresent(module.getNodeFolderId());
            ctx.activate(module);
            ctx.activate(workstream);
            ctx.activate(project);
        } else if (initiative.getNodeWorkstreamId() != null) {
            NodeWorkstream workstream = ctx.getWorkstream(initiative.getNodeWorkstreamId());
            NodeModule module = ctx.getModule(workstream.getNodeModuleId());
            ctx.activateFolderIfPresent(module.getNodeFolderId());
            ctx.activate(module);
            ctx.activate(workstream);
        } else {
            throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND);
        }
        ctx.activate(initiative);
    }

    private void restoreMeasure(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_RESTORE_NOT_FOUND));
        validateBusinessMatch(businessId, measure.getNodeBusinessId());
        // measure는 상위 경로가 비활성일 수 있으므로 먼저 경로를 활성화한다.
        restoreInitiative(businessId, measure.getNodeInitiativeId(), ctx);
        measureRestoreUseCase.restore(businessId, nodeId);
    }

    private void validateBusinessMatch(Long requestBusinessId, Long resolvedBusinessId) {
        if (requestBusinessId == null || !requestBusinessId.equals(resolvedBusinessId)) {
            throw new CustomApiException(BaseErrorCode.NODE_RESTORE_BUSINESS_MISMATCH);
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

    private void validatePermission(User user, Long userId, Long businessId) {
        if (userBusinessRoleQueryUseCase.isSystemAdmin(userId)) {
            return;
        }
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검증으로 변경
        String roleCode = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId).orElse(null);
        Role role = Role.fromCode(roleCode);
        if (role != Role.PMO) {
            throw new CustomApiException(BaseErrorCode.NODE_RESTORE_UNAUTHORIZED);
        }
    }

    private static class RestoreContext {
        private final NodeDeleteQueryPort nodeDeleteQueryPort;
        private final String updId;
        private final LocalDateTime updDtm;
        private final Map<Long, NodeFolder> folderCache = new HashMap<>();
        private final Map<Long, NodeModule> moduleCache = new HashMap<>();
        private final Map<Long, NodeWorkstream> workstreamCache = new HashMap<>();
        private final Map<Long, NodeProject> projectCache = new HashMap<>();
        private final Map<Long, NodeInitiative> initiativeCache = new HashMap<>();
        private final Set<String> activated = new HashSet<>();

        private RestoreContext(NodeDeleteQueryPort nodeDeleteQueryPort, String updId, LocalDateTime updDtm) {
            this.nodeDeleteQueryPort = nodeDeleteQueryPort;
            this.updId = updId;
            this.updDtm = updDtm;
        }

        private NodeFolder getFolder(Long id) {
            return folderCache.computeIfAbsent(id, key -> nodeDeleteQueryPort.findFolderById(key)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND)));
        }

        private NodeModule getModule(Long id) {
            return moduleCache.computeIfAbsent(id, key -> nodeDeleteQueryPort.findModuleById(key)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND)));
        }

        private NodeWorkstream getWorkstream(Long id) {
            return workstreamCache.computeIfAbsent(id, key -> nodeDeleteQueryPort.findWorkstreamById(key)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND)));
        }

        private NodeProject getProject(Long id) {
            return projectCache.computeIfAbsent(id, key -> nodeDeleteQueryPort.findProjectById(key)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND)));
        }

        private NodeInitiative getInitiative(Long id) {
            return initiativeCache.computeIfAbsent(id, key -> nodeDeleteQueryPort.findInitiativeById(key)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND)));
        }

        private void activateFolderIfPresent(Long folderId) {
            if (folderId == null) {
                return;
            }
            activate(getFolder(folderId));
        }

        private void activate(NodeFolder folder) {
            if (markActivated(NodeType.FOLDER, folder.getId()) && !Boolean.TRUE.equals(folder.getIsActive())) {
                folder.activate(updId, updDtm);
            }
        }

        private void activate(NodeModule module) {
            if (markActivated(NodeType.MODULE, module.getId()) && !Boolean.TRUE.equals(module.getIsActive())) {
                module.activate(updId, updDtm);
            }
        }

        private void activate(NodeWorkstream workstream) {
            if (markActivated(NodeType.WORKSTREAM, workstream.getId())
                    && !Boolean.TRUE.equals(workstream.getIsActive())) {
                workstream.activate(updId, updDtm);
            }
        }

        private void activate(NodeProject project) {
            if (markActivated(NodeType.PROJECT, project.getId()) && !Boolean.TRUE.equals(project.getIsActive())) {
                project.activate(updId, updDtm);
            }
        }

        private void activate(NodeInitiative initiative) {
            if (markActivated(NodeType.INITIATIVE, initiative.getId())
                    && !Boolean.TRUE.equals(initiative.getIsActive())) {
                initiative.activate(updId, updDtm);
            }
        }

        private boolean markActivated(NodeType type, Long id) {
            return activated.add(type.value() + ":" + id);
        }
    }
}
