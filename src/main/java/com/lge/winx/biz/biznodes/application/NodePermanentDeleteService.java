package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.biz.biznodes.application.dto.NodePermanentDeleteCommand;
import com.lge.winx.biz.biznodes.application.port.NodePermanentDeleteUseCase;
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
import com.lge.winx.biz.biznodes.persistence.port.NodePermanentDeleteCommandPort;
import com.lge.winx.biz.biznodes.persistence.port.NodePermanentDeleteQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureDeleteUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class NodePermanentDeleteService implements NodePermanentDeleteUseCase {

    private static final String DELETED_NAME_SUFFIX_PREFIX = "__DELETED__";
    private static final int DELETED_NAME_SUFFIX_UUID_LENGTH = 8;
    private static final int NODE_NAME_MAX_LENGTH = 200;

    private final NodeDeleteHistoryPort nodeDeleteHistoryPort;
    private final NodePermanentDeleteCommandPort nodePermanentDeleteCommandPort;
    private final NodePermanentDeleteQueryPort nodePermanentDeleteQueryPort;
    private final MeasureDeleteUseCase measureDeleteUseCase;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_DELETE')")
    public void permanentDelete(NodePermanentDeleteCommand command) {
        Long userId = resolveUserId();
        userExistenceUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_CREATE_USER_NOT_FOUND));

        String updId = String.valueOf(userId);
        LocalDateTime now = AppClock.nowDateTime();

        List<Long> historyIds = command.getHistoryIds();

        log.info("===> [NodePermanentDelete] start businessId={}, userId={}, historyIds={}",
                command.getBusinessId(), userId, historyIds);

        // 1. historyIds 조회 및 검증
        List<NodeDeleteHistory> histories = nodeDeleteHistoryPort.findHistoriesByIds(historyIds);
        if (histories.size() != historyIds.size()) {
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND);
        }
        if (log.isDebugEnabled()) {
            log.debug("[NodePermanentDelete] histories={}", summarizeHistories(histories));
        }
        for (NodeDeleteHistory history : histories) {
            if (!command.getBusinessId().equals(history.getNodeBusinessId())) {
                throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_BUSINESS_MISMATCH);
            }
            // is_rollback=true이면 이미 복구된 이력 (영구삭제 불가)
            if (Boolean.TRUE.equals(history.getIsRollback())) {
                throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_ALREADY_RESTORED);
            }
        }

        // 2. 대상 노드 수집 (historyId별 detail, 중복 제거)
        Map<String, NodeDeleteHistoryDetail> uniqueDetails = new LinkedHashMap<>();
        for (Long historyId : historyIds) {
            List<NodeDeleteHistoryDetail> details = nodeDeleteHistoryPort.findDetailsByHistoryId(historyId);
            if (details == null || details.isEmpty()) {
                throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND);
            }
            if (log.isDebugEnabled()) {
                log.debug("[NodePermanentDelete] historyId={} details={}", historyId, summarizeDetails(details));
            }
            for (NodeDeleteHistoryDetail detail : details) {
                String key = detail.getNodeDeleteTableCode() + ":" + detail.getNodeRefId();
                uniqueDetails.putIfAbsent(key, detail);
            }
        }
        if (log.isDebugEnabled()) {
            log.debug("[NodePermanentDelete] uniqueDetails={}", summarizeUniqueDetails(uniqueDetails));
        }

        // 3. 보수적 정책 체크: 대상 노드들의 하위 노드를 참조하는 미복구 history detail이 존재하면 실패
        validateNoUnrestoredChildHistories(uniqueDetails);

        // 4. 대상 노드 이름 mangling + is_active=false + upd_id/upd_dtm 갱신
        for (NodeDeleteHistoryDetail detail : uniqueDetails.values()) {
            NodeType type = NodeDeleteTableCode.fromCode(detail.getNodeDeleteTableCode()).type();
            Long nodeId = detail.getNodeRefId();
            permanentDeleteNode(type, nodeId, command.getBusinessId(), updId, now);
        }

        // 5. history + detail 물리 삭제
        nodePermanentDeleteCommandPort.deleteHistoriesAndDetails(historyIds);

        if (log.isInfoEnabled()) {
            log.info("===> [NodePermanentDelete] businessId={}, historyIds={}, targets={}",
                    command.getBusinessId(), historyIds, uniqueDetails.keySet());
        }
    }

    private void validateNoUnrestoredChildHistories(Map<String, NodeDeleteHistoryDetail> uniqueDetails) {
        List<Long> folderIds = new ArrayList<>();
        List<Long> moduleIds = new ArrayList<>();
        List<Long> workstreamIds = new ArrayList<>();
        List<Long> projectIds = new ArrayList<>();
        List<Long> initiativeIds = new ArrayList<>();
        List<Long> measureIds = new ArrayList<>();

        for (NodeDeleteHistoryDetail detail : uniqueDetails.values()) {
            NodeType type = NodeDeleteTableCode.fromCode(detail.getNodeDeleteTableCode()).type();
            switch (type) {
                case FOLDER -> folderIds.add(detail.getNodeRefId());
                case MODULE -> moduleIds.add(detail.getNodeRefId());
                case WORKSTREAM -> workstreamIds.add(detail.getNodeRefId());
                case PROJECT -> projectIds.add(detail.getNodeRefId());
                case INITIATIVE -> initiativeIds.add(detail.getNodeRefId());
                case MEASURE -> measureIds.add(detail.getNodeRefId());
                default -> { }
            }
        }

        if (log.isDebugEnabled()) {
            log.debug("[NodePermanentDelete] validate children folderIds={}, moduleIds={}, workstreamIds={}, projectIds={}, initiativeIds={}, measureIds={}",
                    folderIds, moduleIds, workstreamIds, projectIds, initiativeIds, measureIds);
        }

        if (!folderIds.isEmpty()
                && nodePermanentDeleteQueryPort.existsUnrestoredModuleHistoryByFolderIds(folderIds, moduleIds)) {
            log.warn("Permanent delete blocked: parentType=FOLDER, parentIds={}, excludedModuleIds={}", folderIds, moduleIds);
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY);
        }
        if (!moduleIds.isEmpty()
                && nodePermanentDeleteQueryPort.existsUnrestoredWorkstreamHistoryByModuleIds(moduleIds, workstreamIds)) {
            log.warn("Permanent delete blocked: parentType=MODULE, parentIds={}, excludedWorkstreamIds={}", moduleIds, workstreamIds);
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY);
        }
        if (!workstreamIds.isEmpty()
                && nodePermanentDeleteQueryPort.existsUnrestoredProjectHistoryByWorkstreamIds(workstreamIds, projectIds)) {
            log.warn("Permanent delete blocked: parentType=WORKSTREAM, childType=PROJECT, parentIds={}, excludedProjectIds={}",
                    workstreamIds, projectIds);
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY);
        }
        if (!workstreamIds.isEmpty()
                && nodePermanentDeleteQueryPort.existsUnrestoredInitiativeHistoryByWorkstreamIds(workstreamIds, initiativeIds)) {
            log.warn("Permanent delete blocked: parentType=WORKSTREAM, childType=INITIATIVE, parentIds={}, excludedInitiativeIds={}",
                    workstreamIds, initiativeIds);
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY);
        }
        if (!projectIds.isEmpty()
                && nodePermanentDeleteQueryPort.existsUnrestoredInitiativeHistoryByProjectIds(projectIds, initiativeIds)) {
            log.warn("Permanent delete blocked: parentType=PROJECT, parentIds={}, excludedInitiativeIds={}",
                    projectIds, initiativeIds);
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY);
        }
        if (!initiativeIds.isEmpty()
                && nodePermanentDeleteQueryPort.existsUnrestoredMeasureHistoryByInitiativeIds(initiativeIds, measureIds)) {
            log.warn("Permanent delete blocked: parentType=INITIATIVE, parentIds={}, excludedMeasureIds={}",
                    initiativeIds, measureIds);
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY);
        }

    }

    private void permanentDeleteNode(NodeType type, Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        switch (type) {
            case FOLDER -> permanentDeleteFolder(nodeId, businessId, updId, updDtm);
            case MODULE -> permanentDeleteModule(nodeId, businessId, updId, updDtm);
            case WORKSTREAM -> permanentDeleteWorkstream(nodeId, businessId, updId, updDtm);
            case PROJECT -> permanentDeleteProject(nodeId, businessId, updId, updDtm);
            case INITIATIVE -> permanentDeleteInitiative(nodeId, businessId, updId, updDtm);
            case MEASURE -> measureDeleteUseCase.permanentDelete(businessId, nodeId, updId, updDtm);
            default -> throw new CustomApiException(BaseErrorCode.NODE_DELETE_UNSUPPORTED_TYPE);
        }
    }

    private void permanentDeleteFolder(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeFolder folder = nodePermanentDeleteQueryPort.findFolderById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, folder.getNodeBusinessId());
        // NodeFolder has @Setter so setters are available
        folder.setName(buildDeletedName(folder.getName()));
        folder.setIsActive(false);
        folder.setUpdId(updId);
        folder.setUpdDtm(updDtm);
    }

    private void permanentDeleteModule(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeModule module = nodePermanentDeleteQueryPort.findModuleById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, module.getNodeBusinessId());
        module.permanentDelete(buildDeletedName(module.getName()), updId, updDtm);
    }

    private void permanentDeleteWorkstream(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeWorkstream workstream = nodePermanentDeleteQueryPort.findWorkstreamById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, workstream.getNodeBusinessId());
        workstream.permanentDelete(buildDeletedName(workstream.getName()), updId, updDtm);
    }

    private void permanentDeleteProject(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeProject project = nodePermanentDeleteQueryPort.findProjectById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, project.getNodeBusinessId());
        project.permanentDelete(buildDeletedName(project.getName()), updId, updDtm);
    }

    private void permanentDeleteInitiative(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodePermanentDeleteQueryPort.findInitiativeById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, initiative.getNodeBusinessId());
        initiative.permanentDelete(buildDeletedName(initiative.getName()), updId, updDtm);
    }

    private void validateBusiness(Long expected, Long actual) {
        if (expected == null || !expected.equals(actual)) {
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_BUSINESS_MISMATCH);
        }
    }

    private Long resolveUserId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    private List<String> summarizeHistories(List<NodeDeleteHistory> histories) {
        return histories.stream()
                .map(history -> "historyId=" + history.getId()
                        + ", businessId=" + history.getNodeBusinessId()
                        + ", rollback=" + history.getIsRollback())
                .toList();
    }

    private List<String> summarizeDetails(List<NodeDeleteHistoryDetail> details) {
        return details.stream()
                .map(detail -> "historyId=" + detail.getNodeDeleteHistoryId()
                        + ", tableCode=" + detail.getNodeDeleteTableCode()
                        + ", nodeRefId=" + detail.getNodeRefId())
                .toList();
    }

    private List<String> summarizeUniqueDetails(Map<String, NodeDeleteHistoryDetail> uniqueDetails) {
        return uniqueDetails.values().stream()
                .map(detail -> detail.getNodeDeleteTableCode() + ":" + detail.getNodeRefId())
                .toList();
    }

    private String buildDeletedName(String originalName) {
        String suffix = DELETED_NAME_SUFFIX_PREFIX + UUID.randomUUID().toString().replace("-", "")
                .substring(0, DELETED_NAME_SUFFIX_UUID_LENGTH);
        String safeName = originalName == null ? "NODE" : originalName;
        int maxBaseLength = Math.max(0, NODE_NAME_MAX_LENGTH - suffix.length());
        String baseName = safeName.length() > maxBaseLength ? safeName.substring(0, maxBaseLength) : safeName;
        return baseName + suffix;
    }
}
