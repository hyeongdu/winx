package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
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
import com.lge.winx.biz.biznodes.persistence.port.NodeNameDuplicateCheckPort;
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
import org.springframework.security.access.prepost.PreAuthorize;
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
    private final NodeNameDuplicateCheckPort nodeNameDuplicateCheckPort;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_DELETE_RESTORE')")
    public void restore(NodeRestoreCommand command) {
        Long userId = resolveUserId();
        resolveUser(userId);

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
            String key = nodeKey(NodeDeleteTableCode.fromCode(detail.getNodeDeleteTableCode()).type(), detail.getNodeRefId());
            uniqueDetails.putIfAbsent(key, detail);
        }

        Set<String> requestedNodeKeys = uniqueDetails.keySet();
        for (NodeDeleteHistoryDetail detail : uniqueDetails.values()) {
            validateRestorable(detail, command.getBusinessId(), requestedNodeKeys, ctx);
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
                case MEASURE -> restoreMeasure(command.getBusinessId(), nodeId);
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
            if (nodeNameDuplicateCheckPort.existsModuleNameByFolderId(
                    module.getNodeFolderId(), module.getName(), nodeId)) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else if (nodeNameDuplicateCheckPort.existsModuleNameByBusinessId(businessId, module.getName(), nodeId)) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }

        ctx.activate(module);
    }

    private void restoreWorkstream(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeWorkstream workstream = ctx.getWorkstream(nodeId);
        validateBusinessMatch(businessId, workstream.getNodeBusinessId());

        if (nodeNameDuplicateCheckPort.existsWorkstreamNameByModuleId(
                workstream.getNodeModuleId(), workstream.getName(), nodeId)) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }

        ctx.activate(workstream);
    }

    private void restoreProject(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeProject project = ctx.getProject(nodeId);
        validateBusinessMatch(businessId, project.getNodeBusinessId());

        if (nodeNameDuplicateCheckPort.existsProjectNameByWorkstreamId(
                project.getNodeWorkstreamId(), project.getName(), nodeId)) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }

        ctx.activate(project);
    }

    private void restoreInitiative(Long businessId, Long nodeId, RestoreContext ctx) {
        NodeInitiative initiative = ctx.getInitiative(nodeId);
        validateBusinessMatch(businessId, initiative.getNodeBusinessId());

        if (initiative.getNodeProjectId() != null) {
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByProjectId(
                    initiative.getNodeProjectId(), initiative.getName(), nodeId)) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else if (initiative.getNodeWorkstreamId() != null) {
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByWorkstreamId(
                    initiative.getNodeWorkstreamId(), initiative.getName(), nodeId)) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else {
            throw new CustomApiException(BaseErrorCode.NODE_RESTORE_PARENT_HISTORY_REQUIRED);
        }

        ctx.activate(initiative);
    }

    private void restoreMeasure(Long businessId, Long nodeId) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_RESTORE_NOT_FOUND));
        validateBusinessMatch(businessId, measure.getNodeBusinessId());
        measureRestoreUseCase.restore(businessId, nodeId);
    }

    private void validateRestorable(NodeDeleteHistoryDetail detail, Long businessId, Set<String> requestedNodeKeys,
            RestoreContext ctx) {
        NodeType type = NodeDeleteTableCode.fromCode(detail.getNodeDeleteTableCode()).type();
        Long nodeId = detail.getNodeRefId();
        switch (type) {
            case FOLDER -> validateBusinessMatch(businessId, ctx.getFolder(nodeId).getNodeBusinessId());
            case MODULE -> validateModuleRestorable(businessId, ctx.getModule(nodeId), requestedNodeKeys, ctx);
            case WORKSTREAM -> validateWorkstreamRestorable(businessId, ctx.getWorkstream(nodeId), requestedNodeKeys, ctx);
            case PROJECT -> validateProjectRestorable(businessId, ctx.getProject(nodeId), requestedNodeKeys, ctx);
            case INITIATIVE -> validateInitiativeRestorable(businessId, ctx.getInitiative(nodeId), requestedNodeKeys, ctx);
            case MEASURE -> validateMeasureRestorable(businessId, nodeId, requestedNodeKeys, ctx);
            default -> throw new CustomApiException(BaseErrorCode.NODE_RESTORE_UNSUPPORTED_TYPE);
        }
    }

    private void validateModuleRestorable(Long businessId, NodeModule module, Set<String> requestedNodeKeys,
            RestoreContext ctx) {
        validateBusinessMatch(businessId, module.getNodeBusinessId());
        requireParentRestorable(NodeType.FOLDER, module.getNodeFolderId(), requestedNodeKeys, ctx);
    }

    private void validateWorkstreamRestorable(Long businessId, NodeWorkstream workstream, Set<String> requestedNodeKeys,
            RestoreContext ctx) {
        validateBusinessMatch(businessId, workstream.getNodeBusinessId());
        requireParentRestorable(NodeType.MODULE, workstream.getNodeModuleId(), requestedNodeKeys, ctx);
    }

    private void validateProjectRestorable(Long businessId, NodeProject project, Set<String> requestedNodeKeys,
            RestoreContext ctx) {
        validateBusinessMatch(businessId, project.getNodeBusinessId());
        requireParentRestorable(NodeType.WORKSTREAM, project.getNodeWorkstreamId(), requestedNodeKeys, ctx);
    }

    private void validateInitiativeRestorable(Long businessId, NodeInitiative initiative, Set<String> requestedNodeKeys,
            RestoreContext ctx) {
        validateBusinessMatch(businessId, initiative.getNodeBusinessId());
        if (initiative.getNodeProjectId() != null) {
            requireParentRestorable(NodeType.PROJECT, initiative.getNodeProjectId(), requestedNodeKeys, ctx);
            return;
        }
        if (initiative.getNodeWorkstreamId() != null) {
            requireParentRestorable(NodeType.WORKSTREAM, initiative.getNodeWorkstreamId(), requestedNodeKeys, ctx);
            return;
        }
        throw new CustomApiException(BaseErrorCode.NODE_RESTORE_PARENT_HISTORY_REQUIRED);
    }

    private void validateMeasureRestorable(Long businessId, Long measureId, Set<String> requestedNodeKeys,
            RestoreContext ctx) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_RESTORE_NOT_FOUND));
        validateBusinessMatch(businessId, measure.getNodeBusinessId());
        requireParentRestorable(NodeType.INITIATIVE, measure.getNodeInitiativeId(), requestedNodeKeys, ctx);
    }

    private void requireParentRestorable(NodeType parentType, Long parentId, Set<String> requestedNodeKeys,
            RestoreContext ctx) {
        if (parentId == null) {
            return;
        }

        String key = nodeKey(parentType, parentId);
        if (requestedNodeKeys.contains(key)) {
            return;
        }
        if (isParentActive(parentType, parentId, ctx)) {
            return;
        }

        // 상위 노드가 비활성인데 삭제 이력이 없으면 복구 안내가 아니라 정합성 오류다.
        String parentName = resolveParentName(parentType, parentId, ctx);
        Long blockingHistoryId = nodeDeleteHistoryPort.findActiveHistoryId(NodeDeleteTableCode.from(parentType).code(), parentId)
                .orElse(null);
        if (blockingHistoryId == null) {
            log.warn("Parent node is inactive but no delete history found. type={}, id={}, name={}",
                    parentType, parentId, parentName);
            throw new CustomApiException(
                    BaseErrorCode.NODE_RESTORE_HISTORY_INCONSISTENT,
                    "Parent node (" + parentType.value() + " " + parentName + ") is inactive but has no delete history.");
        }
        throw new CustomApiException(
                BaseErrorCode.NODE_RESTORE_PARENT_HISTORY_REQUIRED,
                buildBlockedParentMessage(parentType, parentName, blockingHistoryId));
    }

    private boolean isParentActive(NodeType parentType, Long parentId, RestoreContext ctx) {
        return switch (parentType) {
            case FOLDER -> Boolean.TRUE.equals(ctx.getFolder(parentId).getIsActive());
            case MODULE -> Boolean.TRUE.equals(ctx.getModule(parentId).getIsActive());
            case WORKSTREAM -> Boolean.TRUE.equals(ctx.getWorkstream(parentId).getIsActive());
            case PROJECT -> Boolean.TRUE.equals(ctx.getProject(parentId).getIsActive());
            case INITIATIVE -> Boolean.TRUE.equals(ctx.getInitiative(parentId).getIsActive());
            default -> throw new CustomApiException(BaseErrorCode.NODE_RESTORE_UNSUPPORTED_TYPE);
        };
    }

    private String resolveParentName(NodeType parentType, Long parentId, RestoreContext ctx) {
        return switch (parentType) {
            case FOLDER -> ctx.getFolder(parentId).getName();
            case MODULE -> ctx.getModule(parentId).getName();
            case WORKSTREAM -> ctx.getWorkstream(parentId).getName();
            case PROJECT -> ctx.getProject(parentId).getName();
            case INITIATIVE -> ctx.getInitiative(parentId).getName();
            default -> throw new CustomApiException(BaseErrorCode.NODE_RESTORE_UNSUPPORTED_TYPE);
        };
    }

    private String buildBlockedParentMessage(NodeType parentType, String parentName, Long blockingHistoryId) {
        String displayName = (parentName == null || parentName.isBlank()) ? parentType.value() : parentName;
        if (blockingHistoryId == null) {
            return "Parent node (" + parentType.value() + " " + displayName + ") is deleted. Restore the parent node first.";
        }
        return "Parent node (" + parentType.value() + " " + displayName + ") is deleted. "
                + "Restore parent delete history (historyId: " + blockingHistoryId + ") together.";
    }

    private String nodeKey(NodeType type, Long nodeId) {
        return NodeDeleteTableCode.from(type).code() + ":" + nodeId;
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
