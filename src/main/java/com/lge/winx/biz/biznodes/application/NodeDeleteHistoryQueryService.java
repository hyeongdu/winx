package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryHeadDto;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryItemDto;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistorySearchCommand;
import com.lge.winx.biz.biznodes.application.dto.NodePathContextDto;
import com.lge.winx.biz.biznodes.application.port.NodeDeleteHistoryQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeDeleteTableCode;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.port.NodeDeleteHistoryQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodePathQueryPort;
import com.lge.winx.shared.paging.PageRes;
import com.lge.winx.shared.paging.PageSortUtil;
import com.lge.winx.shared.paging.PagingUtil;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@Slf4j
public class NodeDeleteHistoryQueryService implements NodeDeleteHistoryQueryUseCase {

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 10;
    private static final List<String> SORT_ALLOW_LIST = List.of("regDtm");

    private final NodeDeleteHistoryQueryPort nodeDeleteHistoryQueryPort;
    private final NodePathQueryPort nodePathQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_DELETE_HISTORY_VIEW')")
    public PageRes<List<NodeDeleteHistoryItemDto>> search(NodeDeleteHistorySearchCommand command) {
        // 페이징 기본값 보정
        int page = command.getPage() != null ? command.getPage() : DEFAULT_PAGE;
        int size = command.getSize() != null ? command.getSize() : DEFAULT_SIZE;

        // 삭제일 범위는 reg_dtm 기준, 시작/종료를 LocalDateTime으로 변환
        LocalDateTime start = toStart(command.getStartDate());
        LocalDateTime endExclusive = toEndExclusive(command.getEndDate());
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "regDtm"));
        // 정렬 파라미터 화이트리스트 검증
        PageSortUtil.validateSort(pageable, SORT_ALLOW_LIST);

        if (log.isInfoEnabled()) {
            log.info("===> [DeleteHistorySearch] businessId={}, keyword={}, start={}, endExclusive={}, page={}, size={}",
                    command.getBusinessId(), command.getKeyword(), start, endExclusive, page, size);
        }

        // 히스토리 단위로 조회하며, 최상위 계층(detail min code)만 대표로 가져옴
        Page<NodeDeleteHistoryHeadDto> headPage = nodeDeleteHistoryQueryPort.findTopDetailPage(
                command.getBusinessId(),
                command.getKeyword(),
                start,
                endExclusive,
                pageable);
        if (headPage.isEmpty()) {
            if (log.isDebugEnabled()) {
                log.debug("===> [DeleteHistorySearch] empty result");
            }
            return PagingUtil.buildPagingRes(List.of(), 0, page, size, Sort.by(Sort.Direction.DESC, "regDtm"));
        }
        // 경로/노드명은 서비스에서 조립 (bulk path 조회 + 캐시)
        ResolveCache cache = ResolveCache.fromHeads(headPage.getContent(), nodePathQueryPort);
        List<NodeDeleteHistoryItemDto> content = buildItemsFromHead(headPage.getContent(), cache);
        if (log.isDebugEnabled()) {
            log.debug("===> [DeleteHistorySearch] returned={}, total={}",
                    content.size(), headPage.getTotalElements());
        }
        return PagingUtil.buildPagingRes(content,
                (int) headPage.getTotalElements(), page, size, Sort.by(Sort.Direction.DESC, "regDtm"));
    }

    private List<NodeDeleteHistoryItemDto> buildItemsFromHead(
            List<NodeDeleteHistoryHeadDto> heads, ResolveCache cache) {
        // 삭제자 이름은 사용자 테이블 조회 결과를 우선, 실패 시 regId 그대로 사용
        return heads.stream().map(head -> {
            NodeDeleteTableCode tableCode = NodeDeleteTableCode.fromCode(head.getTableCode());
            NodeInfo info = resolveNodeInfo(tableCode.type(), head.getNodeId(), cache, head);
            String deletedBy = resolveDeletedBy(head.getDeletedBy(), cache);
            return new NodeDeleteHistoryItemDto(
                    head.getHistoryId(),
                    info.type.value(),
                    info.nodeId,
                    info.nodeName,
                    info.path,
                    head.getDeletedAt(),
                    deletedBy);
        }).toList();
    }

    private LocalDateTime toStart(LocalDate date) {
        return date != null ? date.atStartOfDay() : null;
    }

    private LocalDateTime toEndExclusive(LocalDate date) {
        return date != null ? date.plusDays(1).atStartOfDay() : null;
    }

    private NodeInfo resolveNodeInfo(NodeType type, Long nodeId, ResolveCache cache, NodeDeleteHistoryHeadDto head) {
        try {
            return switch (type) {
                case FOLDER -> resolveFolderInfo(nodeId, cache);
                case MODULE -> resolveModuleInfo(nodeId, cache);
                case WORKSTREAM -> resolveWorkstreamInfo(nodeId, cache);
                case PROJECT -> resolveProjectInfo(nodeId, cache);
                case INITIATIVE -> resolveInitiativeInfo(nodeId, cache);
                case MEASURE -> resolveMeasureInfo(nodeId, cache);
                default -> throw new IllegalArgumentException("Unsupported type: " + type);
            };
        } catch (RuntimeException ex) {
            if (log.isWarnEnabled()) {
                log.warn("===> [DeleteHistorySearch] path resolve failed. historyId={}, tableCode={}, type={}, nodeId={}",
                        head.getHistoryId(), head.getTableCode(), type, nodeId, ex);
            }
            return new NodeInfo(type, nodeId, null, "[삭제된 노드]", "");
        }
    }

    private NodeInfo resolveFolderInfo(Long nodeId, ResolveCache cache) {
        NodePathContextDto ctx = cache.folderPath(nodeId);
        String path = joinPath(ctx.getBusinessName(), ctx.getFolderName());
        return new NodeInfo(NodeType.FOLDER, nodeId, ctx.getBusinessId(), ctx.getFolderName(), path);
    }

    private NodeInfo resolveModuleInfo(Long nodeId, ResolveCache cache) {
        NodePathContextDto ctx = cache.modulePath(nodeId);
        String path = joinPath(ctx.getBusinessName(), ctx.getFolderName(), ctx.getModuleName());
        return new NodeInfo(NodeType.MODULE, nodeId, ctx.getBusinessId(), ctx.getModuleName(), path);
    }

    private NodeInfo resolveWorkstreamInfo(Long nodeId, ResolveCache cache) {
        NodePathContextDto ctx = cache.workstreamPath(nodeId);
        String path = joinPath(ctx.getBusinessName(), ctx.getFolderName(), ctx.getModuleName(), ctx.getWorkstreamName());
        return new NodeInfo(NodeType.WORKSTREAM, nodeId, ctx.getBusinessId(), ctx.getWorkstreamName(), path);
    }

    private NodeInfo resolveProjectInfo(Long nodeId, ResolveCache cache) {
        NodePathContextDto ctx = cache.projectPath(nodeId);
        String path = joinPath(ctx.getBusinessName(), ctx.getFolderName(), ctx.getModuleName(),
                ctx.getWorkstreamName(), ctx.getProjectName());
        return new NodeInfo(NodeType.PROJECT, nodeId, ctx.getBusinessId(), ctx.getProjectName(), path);
    }

    private NodeInfo resolveInitiativeInfo(Long nodeId, ResolveCache cache) {
        NodePathContextDto ctx = cache.initiativePath(nodeId);
        String path = joinPath(ctx.getBusinessName(), ctx.getFolderName(), ctx.getModuleName(),
                ctx.getWorkstreamName(), ctx.getProjectName(), ctx.getInitiativeName());
        return new NodeInfo(NodeType.INITIATIVE, nodeId, ctx.getBusinessId(), ctx.getInitiativeName(), path);
    }

    private NodeInfo resolveMeasureInfo(Long nodeId, ResolveCache cache) {
        NodePathContextDto ctx = cache.measurePath(nodeId);
        String path = joinPath(ctx.getBusinessName(), ctx.getFolderName(), ctx.getModuleName(),
                ctx.getWorkstreamName(), ctx.getProjectName(), ctx.getInitiativeName(), ctx.getMeasureName());
        return new NodeInfo(NodeType.MEASURE, nodeId, ctx.getBusinessId(), ctx.getMeasureName(), path);
    }

    private String resolveDeletedBy(String regId, ResolveCache cache) {
        if (regId == null) {
            return "";
        }
        Long userId = parseLongOrNull(regId);
        if (userId == null) {
            return regId;
        }
        return cache.userName(userId, userExistenceUseCase).orElse(regId);
    }

    private String joinPath(String... parts) {
        StringJoiner joiner = new StringJoiner(" > ");
        for (String part : parts) {
            if (part != null && !part.isBlank()) {
                joiner.add(part);
            }
        }
        return joiner.toString();
    }

    private Long parseLongOrNull(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private record NodeInfo(NodeType type, Long nodeId, Long businessId, String nodeName, String path) {
    }

    private static class ResolveCache {
        private final Map<Long, NodePathContextDto> folderPaths;
        private final Map<Long, NodePathContextDto> modulePaths;
        private final Map<Long, NodePathContextDto> workstreamPaths;
        private final Map<Long, NodePathContextDto> projectPaths;
        private final Map<Long, NodePathContextDto> initiativePaths;
        private final Map<Long, NodePathContextDto> measurePaths;
        private final Map<Long, String> userNames = new HashMap<>();
        private final NodePathQueryPort nodePathQueryPort;

        private ResolveCache(
                Map<Long, NodePathContextDto> folderPaths,
                Map<Long, NodePathContextDto> modulePaths,
                Map<Long, NodePathContextDto> workstreamPaths,
                Map<Long, NodePathContextDto> projectPaths,
                Map<Long, NodePathContextDto> initiativePaths,
                Map<Long, NodePathContextDto> measurePaths,
                NodePathQueryPort nodePathQueryPort) {
            this.folderPaths = folderPaths;
            this.modulePaths = modulePaths;
            this.workstreamPaths = workstreamPaths;
            this.projectPaths = projectPaths;
            this.initiativePaths = initiativePaths;
            this.measurePaths = measurePaths;
            this.nodePathQueryPort = nodePathQueryPort;
        }

        private static ResolveCache fromHeads(List<NodeDeleteHistoryHeadDto> heads, NodePathQueryPort port) {
            List<Long> folderIds = new java.util.ArrayList<>();
            List<Long> moduleIds = new java.util.ArrayList<>();
            List<Long> workstreamIds = new java.util.ArrayList<>();
            List<Long> projectIds = new java.util.ArrayList<>();
            List<Long> initiativeIds = new java.util.ArrayList<>();
            List<Long> measureIds = new java.util.ArrayList<>();

            for (NodeDeleteHistoryHeadDto head : heads) {
                NodeDeleteTableCode tableCode = NodeDeleteTableCode.fromCode(head.getTableCode());
                Long nodeId = head.getNodeId();
                switch (tableCode.type()) {
                    case FOLDER -> folderIds.add(nodeId);
                    case MODULE -> moduleIds.add(nodeId);
                    case WORKSTREAM -> workstreamIds.add(nodeId);
                    case PROJECT -> projectIds.add(nodeId);
                    case INITIATIVE -> initiativeIds.add(nodeId);
                    case MEASURE -> measureIds.add(nodeId);
                    default -> {
                    }
                }
            }

            return new ResolveCache(
                    port.findFolderPaths(folderIds),
                    port.findModulePaths(moduleIds),
                    port.findWorkstreamPaths(workstreamIds),
                    port.findProjectPaths(projectIds),
                    port.findInitiativePaths(initiativeIds),
                    port.findMeasurePaths(measureIds),
                    port);
        }

        private NodePathContextDto folderPath(Long id) {
            NodePathContextDto cached = folderPaths.get(id);
            if (cached != null) {
                return cached;
            }
            return nodePathQueryPort.findFolderPath(id).orElseThrow();
        }

        private NodePathContextDto modulePath(Long id) {
            NodePathContextDto cached = modulePaths.get(id);
            if (cached != null) {
                return cached;
            }
            return nodePathQueryPort.findModulePath(id).orElseThrow();
        }

        private NodePathContextDto workstreamPath(Long id) {
            NodePathContextDto cached = workstreamPaths.get(id);
            if (cached != null) {
                return cached;
            }
            return nodePathQueryPort.findWorkstreamPath(id).orElseThrow();
        }

        private NodePathContextDto projectPath(Long id) {
            NodePathContextDto cached = projectPaths.get(id);
            if (cached != null) {
                return cached;
            }
            return nodePathQueryPort.findProjectPath(id).orElseThrow();
        }

        private NodePathContextDto initiativePath(Long id) {
            NodePathContextDto cached = initiativePaths.get(id);
            if (cached != null) {
                return cached;
            }
            return nodePathQueryPort.findInitiativePath(id).orElseThrow();
        }

        private NodePathContextDto measurePath(Long id) {
            NodePathContextDto cached = measurePaths.get(id);
            if (cached != null) {
                return cached;
            }
            return nodePathQueryPort.findMeasurePath(id).orElseThrow();
        }

        private Optional<String> userName(Long id, UserExistenceUseCase useCase) {
            String cached = userNames.get(id);
            if (cached != null) {
                return Optional.of(cached);
            }
            Optional<User> user = useCase.findById(id);
            user.map(User::getName).ifPresent(name -> userNames.put(id, name));
            return user.map(User::getName);
        }
    }
}
