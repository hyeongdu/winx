package com.lge.winx.old.feature.node;

import com.lge.winx.old.feature.node.dto.CreateNodeRequest;
import com.lge.winx.old.feature.node.dto.MoveNodeRequest;
import com.lge.winx.old.feature.node.dto.RenameNodeRequest;
import com.lge.winx.old.feature.node.dto.UpdateNodeRequest;
import com.lge.winx.old.feature.node.dto.ModuleDetailDto;
import com.lge.winx.old.feature.node.dto.NodeDetailDto;
import com.lge.winx.old.feature.node.dto.NodeDto;
import com.lge.winx.old.feature.user.PermissionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Slf4j
@RestController
@RequestMapping("/v1/hierarchy")
@RequiredArgsConstructor
public class LegacyNodeController {

    private final NodeService nodeService;

    private final PermissionService permissionService;

    /**
     * PMO 또는 ADMIN 권한 체크 (DB 기반)
     */
    private void checkPermission(HttpServletRequest request) {
        Object permissionObj = request.getAttribute("permissionCode");
        String permissionName = permissionObj != null ? permissionObj.toString() : null;

        Object userIdObj = request.getAttribute("userId");
        String userId = userIdObj != null ? userIdObj.toString() : null;

        if (!permissionService.isPmoOrAdminFromRequest(permissionName, userId)) {
            throw new RuntimeException("Access Denied: Only PMO and ADMIN can perform this action.");
        }
    }

    /**
     * 노드 생성 권한 체크 (DB 기반)
     */
    private void checkCreatePermission(HttpServletRequest request, String nodeType) {
        Object permissionObj = request.getAttribute("permissionCode");
        String permissionName = permissionObj != null ? permissionObj.toString() : null;

        Object userIdObj = request.getAttribute("userId");
        String userId = userIdObj != null ? userIdObj.toString() : null;

        log.debug("[NodeController] checkCreatePermission - userId: {}, permissionName: {}, nodeType: {}",
                userId, permissionName, nodeType);

        // 1. PMO, ADMIN은 모든 권한 허용
        if (permissionService.isPmoOrAdminFromRequest(permissionName, userId)) {
            log.debug("[NodeController] Allowed by permission (PMO/ADMIN)");
            return;
        }

        // 2. MEASURE_OWNER는 Measure 타입만 생성 허용
        if (permissionService.checkPermissionFromRequest(PermissionService.PERMISSION_MEASURE_OWNER, permissionName,
                userId)) {
            if ("measure".equalsIgnoreCase(nodeType)) {
                log.debug("[NodeController] Allowed by permission (MEASURE_OWNER for measure)");
                return;
            }
            throw new RuntimeException("Access Denied: Measure Owner can only create Measure nodes.");
        }

        throw new RuntimeException("Access Denied: Only PMO and ADMIN can perform this action.");
    }

    /**
     * 전체 계층 구조 조회 (기존 방식 - 하위 호환성)
     * GET /api/hierarchy
     */
    @GetMapping
    public ResponseEntity<List<NodeDto>> getFullHierarchy() {
        List<NodeDto> hierarchy = nodeService.getFullHierarchy();
        return ResponseEntity.ok(hierarchy);
    }

    /**
     * 최상위 폴더 목록만 조회 (하위 구조 없음)
     * Lazy Loading을 위한 최적화된 API
     * GET /api/hierarchy/top-level
     */
    @GetMapping("/top-level")
    public ResponseEntity<List<NodeDto>> getTopLevelFoldersOnly() {
        List<NodeDto> folders = nodeService.getTopLevelFoldersOnly();
        return ResponseEntity.ok(folders);
    }

    /**
     * 특정 폴더 ID로 시작하는 계층 구조 조회
     * GET /api/hierarchy/folder/{folderId}
     */
    @GetMapping("/folder/{folderId}")
    public ResponseEntity<NodeDto> getHierarchyByFolderId(@PathVariable Long folderId) {
        try {
            NodeDto hierarchy = nodeService.getHierarchyByFolderId(folderId);
            return ResponseEntity.ok(hierarchy);
        } catch (RuntimeException e) {
            // 삭제된 폴더이거나 존재하지 않는 폴더인 경우
            if (e.getMessage() != null &&
                    (e.getMessage().contains("not found") ||
                            e.getMessage().contains("not active") ||
                            e.getMessage().contains("deleted"))) {
                log.warn("[NodeController] Folder not found or deleted: {}", folderId);
                return ResponseEntity.notFound().build();
            }
            log.error("[NodeController] Error getting hierarchy for folder: {}", folderId, e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 생성 가능한 노드 타입 조회
     * GET /api/hierarchy/creatable-types/{parentType}
     */
    @GetMapping("/creatable-types/{parentType}")
    public ResponseEntity<List<String>> getCreatableTypes(@PathVariable String parentType) {
        List<String> types = nodeService.getCreatableTypes(parentType);
        return ResponseEntity.ok(types);
    }

    /**
     * 노드 생성
     */
    @PostMapping("/create")
    public ResponseEntity<NodeDto> createNode(@RequestBody CreateNodeRequest request,
            HttpServletRequest httpRequest) {
        try {
            checkCreatePermission(httpRequest, request.getNodeType());

            NodeDto node = nodeService.createNode(request);
            return ResponseEntity.ok(node);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (RuntimeException e) {
            if (e.getMessage().contains("Access Denied")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Root folder 아래의 모든 Module 목록 조회
     */
    @GetMapping("/modules")
    public ResponseEntity<List<NodeDto>> getRootModules() {
        log.info("[NodeController] getRootModules called");
        List<NodeDto> modules = nodeService.getRootModules();
        log.info("[NodeController] Returning {} modules", modules.size());
        return ResponseEntity.ok(modules);
    }

    /**
     * 특정 Folder 아래의 Module 목록 조회
     */
    @GetMapping("/modules/folder/{folderId}")
    public ResponseEntity<List<NodeDto>> getModulesByFolderId(@PathVariable Long folderId) {
        log.info("[NodeController] getModulesByFolderId called with folderId: {}", folderId);
        List<NodeDto> modules = nodeService.getModulesByFolderId(folderId);
        log.info("[NodeController] Returning {} modules", modules.size());
        return ResponseEntity.ok(modules);
    }

    /**
     * 노드 이동
     */
    @PutMapping("/move")
    public ResponseEntity<?> moveNode(@RequestBody MoveNodeRequest request,
            HttpServletRequest httpRequest) {
        try {
            // 노드 이동 권한도 제한해야 하는지? 일단 PMO/ADMIN 제한에 포함하지 않음 (요청사항은 생성/삭제/이름수정)
            // 하지만 구조 변경이므로 제한하는 것이 안전할 수 있음. 질문자가 명시한 3가지만 적용함.
            // "node를 생성,삭제, 이름 수정 할수 있는 권한은 PMO와 ADMIN에게만 부여해라."

            NodeDto node = nodeService.moveNode(
                    request.getNodeId(),
                    request.getNodeType(),
                    request.getNewParentId(),
                    request.getNewParentType());
            return ResponseEntity.ok(node);
        } catch (IllegalArgumentException e) {
            log.error("Illegal argument in moveNode: {}", e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        } catch (RuntimeException e) {
            log.error("Runtime exception in moveNode: {}", e.getMessage());
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorResponse);
        }
    }

    /**
     * 노드 이름 변경
     */
    @PutMapping("/rename")
    public ResponseEntity<NodeDto> renameNode(@RequestBody RenameNodeRequest request,
            HttpServletRequest httpRequest) {
        try {
            checkPermission(httpRequest);

            NodeDto node = nodeService.renameNode(
                    request.getNodeId(),
                    request.getNodeType(),
                    request.getNewName());
            return ResponseEntity.ok(node);
        } catch (RuntimeException e) {
            if (e.getMessage().contains("Access Denied")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 노드 정보 업데이트 (이름, 설명, 승인권자 등)
     */
    @PutMapping("/update")
    public ResponseEntity<NodeDto> updateNode(@RequestBody UpdateNodeRequest request,
            HttpServletRequest httpRequest) {
        try {
            checkPermission(httpRequest);

            NodeDto node = nodeService.updateNode(request);
            return ResponseEntity.ok(node);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (RuntimeException e) {
            if (e.getMessage().contains("Access Denied")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 노드 삭제
     */
    @DeleteMapping("/delete")
    public ResponseEntity<Void> deleteNode(@RequestParam Long nodeId, @RequestParam String nodeType,
            HttpServletRequest httpRequest) {
        try {
            checkPermission(httpRequest);

            nodeService.deleteNode(nodeId, nodeType);
            return ResponseEntity.ok().build();
        } catch (RuntimeException e) {
            if (e.getMessage().contains("Access Denied")) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * Module 상세 정보 조회
     */
    @GetMapping("/module/{moduleId}")
    public ResponseEntity<ModuleDetailDto> getModuleDetail(@PathVariable Long moduleId) {
        try {
            ModuleDetailDto moduleDetail = nodeService.getModuleDetail(moduleId);
            return ResponseEntity.ok(moduleDetail);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 노드 상세 정보 조회 (승인권자 정보 포함)
     */
    @GetMapping("/detail")
    public ResponseEntity<NodeDetailDto> getNodeDetail(
            @RequestParam Long nodeId,
            @RequestParam String nodeType) {
        try {
            NodeDetailDto nodeDetail = nodeService.getNodeDetail(nodeId, nodeType);
            return ResponseEntity.ok(nodeDetail);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 노드의 전체 경로 조회
     * GET /v1/hierarchy/path?nodeId=1&nodeType=folder
     */
    @GetMapping("/path")
    public ResponseEntity<List<String>> getNodePath(
            @RequestParam Long nodeId,
            @RequestParam String nodeType) {
        try {
            List<String> path = nodeService.getNodePath(nodeId, nodeType);
            return ResponseEntity.ok(path);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 특정 Module 하위의 Workstream 목록 조회
     */
    @GetMapping("/workstreams/module/{moduleId}")
    public ResponseEntity<List<NodeDto>> getWorkstreamsByModuleId(@PathVariable Long moduleId) {
        try {
            List<NodeDto> workstreams = nodeService.getWorkstreamsByModuleId(moduleId);
            return ResponseEntity.ok(workstreams);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 특정 Workstream 하위의 Project 목록 조회
     */
    @GetMapping("/projects/workstream/{workstreamId}")
    public ResponseEntity<List<NodeDto>> getProjectsByWorkstreamId(@PathVariable Long workstreamId) {
        try {
            List<NodeDto> projects = nodeService.getProjectsByWorkstreamId(workstreamId);
            return ResponseEntity.ok(projects);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 특정 Project 하위의 Initiative 목록 조회
     */
    @GetMapping("/initiatives/project/{projectId}")
    public ResponseEntity<List<NodeDto>> getInitiativesByProjectId(@PathVariable Long projectId) {
        try {
            List<NodeDto> initiatives = nodeService.getInitiativesByProjectId(projectId);
            return ResponseEntity.ok(initiatives);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 특정 Workstream 하위의 Initiative 목록 조회 (project_id가 null인 것만)
     */
    @GetMapping("/initiatives/workstream/{workstreamId}")
    public ResponseEntity<List<NodeDto>> getInitiativesByWorkstreamId(@PathVariable Long workstreamId) {
        try {
            List<NodeDto> initiatives = nodeService.getInitiativesByWorkstreamId(workstreamId);
            return ResponseEntity.ok(initiatives);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
