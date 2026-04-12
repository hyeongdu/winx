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
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteQueryPort;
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
    private final NodeDeleteQueryPort nodeDeleteQueryPort;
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

        // 1. historyIds 조회 및 검증
        List<NodeDeleteHistory> histories = nodeDeleteHistoryPort.findHistoriesByIds(historyIds);
        if (histories.size() != historyIds.size()) {
            throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND);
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
            for (NodeDeleteHistoryDetail detail : details) {
                String key = detail.getNodeDeleteTableCode() + ":" + detail.getNodeRefId();
                uniqueDetails.putIfAbsent(key, detail);
            }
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
        nodeDeleteHistoryPort.deleteHistoriesAndDetails(historyIds);

        if (log.isInfoEnabled()) {
            log.info("===> [NodePermanentDelete] businessId={}, historyIds={}, targets={}",
                    command.getBusinessId(), historyIds, uniqueDetails.keySet());
        }
    }

    /**
     * 대상 노드들의 하위 노드를 참조하는 미복구(is_rollback=false) history detail이 존재하면 예외.
     * 전략: 각 타입별로 영구삭제 대상 nodeId를 상위로 가진 하위 노드 ID를 조회하고,
     * 그 하위 노드들이 미복구 history detail에 존재하는지 확인.
     */
    private void validateNoUnrestoredChildHistories(Map<String, NodeDeleteHistoryDetail> uniqueDetails) {
        List<Long> folderIds = new ArrayList<>();
        List<Long> moduleIds = new ArrayList<>();
        List<Long> workstreamIds = new ArrayList<>();
        List<Long> projectIds = new ArrayList<>();
        List<Long> initiativeIds = new ArrayList<>();

        for (NodeDeleteHistoryDetail detail : uniqueDetails.values()) {
            NodeType type = NodeDeleteTableCode.fromCode(detail.getNodeDeleteTableCode()).type();
            switch (type) {
                case FOLDER -> folderIds.add(detail.getNodeRefId());
                case MODULE -> moduleIds.add(detail.getNodeRefId());
                case WORKSTREAM -> workstreamIds.add(detail.getNodeRefId());
                case PROJECT -> projectIds.add(detail.getNodeRefId());
                case INITIATIVE -> initiativeIds.add(detail.getNodeRefId());
                default -> { /* MEASURE는 최하위이므로 하위 체크 불필요 */ }
            }
        }

        // 계층적으로 영구삭제 대상 노드 하위의 nodeId 수집 (이미 영구삭제 대상인 것은 제외)
        List<String> childTableCodes = new ArrayList<>();
        List<Long> childNodeRefIds = new ArrayList<>();

        // FOLDER -> MODULE 하위 조회
        for (Long folderId : folderIds) {
            List<Long> childModuleIds = new ArrayList<>(nodeDeleteQueryPort.findModuleIdsByFolderId(folderId));
            childModuleIds.removeAll(moduleIds); // 이미 영구삭제 대상이면 제외
            addChildEntries(NodeDeleteTableCode.MODULE, childModuleIds, childTableCodes, childNodeRefIds);
            // 하위 모듈도 계층 체크에 포함
            moduleIds.addAll(childModuleIds);
        }

        // MODULE -> WORKSTREAM 하위 조회
        if (!moduleIds.isEmpty()) {
            List<Long> childWsIds = new ArrayList<>(nodeDeleteQueryPort.findWorkstreamIdsByModuleIds(moduleIds));
            childWsIds.removeAll(workstreamIds);
            addChildEntries(NodeDeleteTableCode.WORKSTREAM, childWsIds, childTableCodes, childNodeRefIds);
            workstreamIds.addAll(childWsIds);
        }

        // WORKSTREAM -> PROJECT 하위 조회
        if (!workstreamIds.isEmpty()) {
            List<Long> childProjIds = new ArrayList<>(nodeDeleteQueryPort.findProjectIdsByWorkstreamIds(workstreamIds));
            childProjIds.removeAll(projectIds);
            addChildEntries(NodeDeleteTableCode.PROJECT, childProjIds, childTableCodes, childNodeRefIds);
            projectIds.addAll(childProjIds);
        }

        // PROJECT -> INITIATIVE 하위 조회
        if (!projectIds.isEmpty()) {
            List<Long> childInitByProjIds = new ArrayList<>(nodeDeleteQueryPort.findInitiativeIdsByProjectIds(projectIds));
            childInitByProjIds.removeAll(initiativeIds);
            addChildEntries(NodeDeleteTableCode.INITIATIVE, childInitByProjIds, childTableCodes, childNodeRefIds);
            initiativeIds.addAll(childInitByProjIds);
        }

        // WORKSTREAM -> INITIATIVE (project 없이 직접 연결된 경우) 하위 조회
        if (!workstreamIds.isEmpty()) {
            List<Long> childInitByWsIds = new ArrayList<>(nodeDeleteQueryPort.findInitiativeIdsByWorkstreamIds(workstreamIds));
            childInitByWsIds.removeAll(initiativeIds);
            addChildEntries(NodeDeleteTableCode.INITIATIVE, childInitByWsIds, childTableCodes, childNodeRefIds);
            initiativeIds.addAll(childInitByWsIds);
        }

        // INITIATIVE -> MEASURE: initiative 하위의 미복구 MEASURE history detail 체크
        if (!initiativeIds.isEmpty()) {
            addChildEntries(NodeDeleteTableCode.INITIATIVE, initiativeIds, childTableCodes, childNodeRefIds);
        }

        if (!childTableCodes.isEmpty() && !childNodeRefIds.isEmpty()) {
            if (nodeDeleteHistoryPort.existsUnrestoredChildHistoryDetails(childTableCodes, childNodeRefIds)) {
                throw new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_HAS_UNRESOLVED_CHILD_HISTORY);
            }
        }
    }

    private void addChildEntries(NodeDeleteTableCode tableCode, List<Long> ids,
            List<String> tableCodes, List<Long> nodeRefIds) {
        for (Long id : ids) {
            tableCodes.add(tableCode.code());
            nodeRefIds.add(id);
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
        NodeFolder folder = nodeDeleteQueryPort.findFolderById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, folder.getNodeBusinessId());
        // NodeFolder has @Setter so setters are available
        folder.setName(buildDeletedName(folder.getName()));
        folder.setIsActive(false);
        folder.setUpdId(updId);
        folder.setUpdDtm(updDtm);
    }

    private void permanentDeleteModule(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeModule module = nodeDeleteQueryPort.findModuleById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, module.getNodeBusinessId());
        module.permanentDelete(buildDeletedName(module.getName()), updId, updDtm);
    }

    private void permanentDeleteWorkstream(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeWorkstream workstream = nodeDeleteQueryPort.findWorkstreamById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, workstream.getNodeBusinessId());
        workstream.permanentDelete(buildDeletedName(workstream.getName()), updId, updDtm);
    }

    private void permanentDeleteProject(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeProject project = nodeDeleteQueryPort.findProjectById(nodeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PERMANENT_DELETE_NOT_FOUND));
        validateBusiness(businessId, project.getNodeBusinessId());
        project.permanentDelete(buildDeletedName(project.getName()), updId, updDtm);
    }

    private void permanentDeleteInitiative(Long nodeId, Long businessId, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeDeleteQueryPort.findInitiativeById(nodeId)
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

    private String buildDeletedName(String originalName) {
        String suffix = DELETED_NAME_SUFFIX_PREFIX + UUID.randomUUID().toString().replace("-", "")
                .substring(0, DELETED_NAME_SUFFIX_UUID_LENGTH);
        String safeName = originalName == null ? "NODE" : originalName;
        int maxBaseLength = Math.max(0, NODE_NAME_MAX_LENGTH - suffix.length());
        String baseName = safeName.length() > maxBaseLength ? safeName.substring(0, maxBaseLength) : safeName;
        return baseName + suffix;
    }
}
