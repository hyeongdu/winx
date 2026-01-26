package com.lge.winx.old.feature.node;

import com.lge.winx.old.domain.hierarchy.*;
import com.lge.winx.old.domain.hierarchy.Module;
import com.lge.winx.old.domain.measure.Measure;
import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.domain.common.CommonMeasureStatus;

import com.lge.winx.old.feature.node.dto.*;
import com.lge.winx.old.feature.node.dto.UpdateNodeRequest;
import com.lge.winx.old.feature.folder.repository.FolderRepository;
import com.lge.winx.old.feature.node.repository.ModuleRepository;
import com.lge.winx.old.feature.node.repository.WorkstreamRepository;
import com.lge.winx.old.feature.node.repository.ProjectRepository;
import com.lge.winx.old.feature.node.repository.InitiativeRepository;
import com.lge.winx.old.feature.measure.common.repository.MeasureRepository;
import com.lge.winx.old.feature.user.UserRepository;
import com.lge.winx.old.feature.commoncode.repository.CommonMeasureStatusRepository;
import com.lge.winx.old.feature.audit.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.util.*;
import java.util.stream.Collectors;
import java.util.ArrayList;
import java.util.Collections;
import java.time.LocalDateTime;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class NodeService {

    @PersistenceContext
    private EntityManager entityManager;

    private final FolderRepository folderRepository;

    private final ModuleRepository moduleRepository;

    private final WorkstreamRepository workstreamRepository;

    private final ProjectRepository projectRepository;

    private final MeasureRepository measureRepository;

    private final InitiativeRepository initiativeRepository;

    private final CommonMeasureStatusRepository commonMeasureStatusRepository;

    private final UserRepository userRepository;

    private final AuditService auditService;

    /**
     * 전체 계층 구조 조회 (level 1 폴더부터 시작)
     * 성능 최적화: 배치 로딩을 사용하여 N+1 쿼리 문제 해결
     * 삭제 후 최신 데이터를 보장하기 위해 새로운 트랜잭션에서 실행
     */
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public List<NodeDto> getFullHierarchy() {
        // 영속성 컨텍스트 클리어하여 항상 최신 데이터 조회
        entityManager.clear();

        // level 1인 최상위 폴더들 조회 (useYn = true만)
        List<Folder> topLevelFolders = folderRepository.findByLevelAndUseYnTrue(1);

        // 추가 안전장치: useYn = true인 폴더만 필터링
        topLevelFolders = topLevelFolders.stream()
                .filter(f -> f.getUseYn() != null && f.getUseYn())
                .collect(Collectors.toList());

        if (topLevelFolders.isEmpty()) {
            return Collections.emptyList();
        }

        // 모든 필요한 데이터를 한 번에 조회 (배치 로딩)
        Map<Long, List<Folder>> childFoldersMap = loadAllChildFolders();
        Map<Long, List<Module>> modsByFolderMap = loadAllModsByFolder();
        Map<Long, List<Workstream>> workstreamsByModMap = loadAllWorkstreamsByMod();
        Map<Long, List<Project>> projectsByWorkstreamMap = loadAllProjectsByWorkstream();
        Map<Long, List<Initiative>> initiativesByWorkstreamMap = loadAllInitiativesByWorkstream();
        Map<Long, List<Initiative>> initiativesByProjectMap = loadAllInitiativesByProject();
        Map<Long, List<Measure>> measuresByModMap = loadAllMeasuresByMod();
        Map<Long, List<Measure>> measuresByWorkstreamMap = loadAllMeasuresByWorkstream();
        Map<Long, List<Measure>> measuresByProjectMap = loadAllMeasuresByProject();
        Map<Long, List<Measure>> measuresByInitiativeMap = loadAllMeasuresByInitiative();

        // 배치 로드된 데이터를 사용하여 노드 빌드
        return topLevelFolders.stream()
                .map(folder -> buildFolderNodeOptimized(
                        folder,
                        childFoldersMap,
                        modsByFolderMap,
                        workstreamsByModMap,
                        projectsByWorkstreamMap,
                        initiativesByWorkstreamMap,
                        initiativesByProjectMap,
                        measuresByModMap,
                        measuresByWorkstreamMap,
                        measuresByProjectMap,
                        measuresByInitiativeMap))
                .filter(node -> node != null) // null인 경우 필터링 (이미 삭제된 폴더)
                .collect(Collectors.toList());
    }

    /**
     * 특정 폴더 ID로 시작하는 계층 구조 조회
     * Closure Table을 사용하여 효율적으로 조회
     */
    /**
     * 특정 폴더 ID로 시작하는 계층 구조 조회
     * Closure Table을 사용하여 효율적으로 조회 (Refactored for Performance)
     * 삭제 후 최신 데이터를 보장하기 위해 새로운 트랜잭션에서 실행
     */
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public NodeDto getHierarchyByFolderId(Long folderId) {
        try {
            // 영속성 컨텍스트 클리어하여 항상 최신 데이터 조회
            entityManager.clear();

            // useYn = true인 폴더만 조회
            Optional<Folder> folderOpt = folderRepository.findByIdAndUseYnTrue(folderId);
            if (!folderOpt.isPresent()) {
                // 폴더가 존재하지 않거나 삭제된 경우
                log.warn("[getHierarchyByFolderId] Folder not found or deleted: {}", folderId);
                throw new RuntimeException("Folder not found or deleted (use_yn = false): " + folderId);
            }
            Folder rootFolder = folderOpt.get();

            // 1. 폴더 계층 조회 (Path Optimization)
            List<Folder> allFolders = new ArrayList<>();
            allFolders.add(rootFolder);

            if (rootFolder.getFolderPath() != null) {
                // Path 기반 일괄 조회 (useYn = true만 반환됨)
                List<Folder> descendants = folderRepository
                        .findByFolderPathStartingWith(rootFolder.getFolderPath() + "/");
                allFolders.addAll(descendants);
            } else {
                // Fallback: Path 정보가 없는 경우 기존 방식(Iterative Fetching) 사용
                List<Long> currentFolderIds = new ArrayList<>();
                currentFolderIds.add(folderId);
                while (!currentFolderIds.isEmpty()) {
                    List<Folder> children = folderRepository.findByParentFolderIdInAndUseYnTrue(currentFolderIds);
                    if (children.isEmpty())
                        break;
                    allFolders.addAll(children);
                    currentFolderIds = children.stream().map(Folder::getId).collect(Collectors.toList());
                }
            }

            // useYn = true인 폴더만 필터링 (추가 안전장치)
            Set<Long> validFolderIds = allFolders.stream()
                    .filter(f -> f.getUseYn() != null && f.getUseYn())
                    .map(Folder::getId)
                    .collect(Collectors.toSet());

            // 2. Module 조회 (Iterative Fetching)
            List<Module> allModules = new ArrayList<>();
            // A. 폴더에 속한 모듈 조회
            List<Module> rootModules = moduleRepository.findByFolderIdInAndUseYnTrue(new ArrayList<>(validFolderIds));
            allModules.addAll(rootModules);
            // ID 중복 제거 (혹시 모를 상황 대비)
            allModules = allModules.stream().distinct().collect(Collectors.toList());

            Set<Long> validModuleIds = allModules.stream().map(Module::getId).collect(Collectors.toSet());

            // 3. Workstream 조회 (Iterative Fetching)
            List<Workstream> allWorkstreams = new ArrayList<>();
            if (!validModuleIds.isEmpty()) {
                List<Workstream> rootWorkstreams = workstreamRepository
                        .findByModuleIdInAndUseYnTrue(new ArrayList<>(validModuleIds));
                allWorkstreams.addAll(rootWorkstreams);
            }
            allWorkstreams = allWorkstreams.stream().distinct().collect(Collectors.toList());
            Set<Long> validWorkstreamIds = allWorkstreams.stream().map(Workstream::getId).collect(Collectors.toSet());

            // 4. Project 조회
            List<Project> allProjects = new ArrayList<>();
            if (!validWorkstreamIds.isEmpty()) {
                List<Project> rootProjects = projectRepository
                        .findByWorkstreamIdInAndUseYnTrue(new ArrayList<>(validWorkstreamIds));
                allProjects.addAll(rootProjects);

            }
            allProjects = allProjects.stream().distinct().collect(Collectors.toList());
            Set<Long> validProjectIds = allProjects.stream().map(Project::getId).collect(Collectors.toSet());

            // 5. Initiative 조회
            List<Initiative> allInitiatives = new ArrayList<>();
            // A. From Workstream
            if (!validWorkstreamIds.isEmpty()) {
                allInitiatives.addAll(
                        initiativeRepository.findByWorkstreamIdInAndUseYnTrue(new ArrayList<>(validWorkstreamIds)));
            }
            // B. From Project
            if (!validProjectIds.isEmpty()) {
                allInitiatives
                        .addAll(initiativeRepository.findByProjectIdInAndUseYnTrue(new ArrayList<>(validProjectIds)));
            }
            allInitiatives = allInitiatives.stream().distinct().collect(Collectors.toList());
            Set<Long> validInitiativeIds = allInitiatives.stream().map(Initiative::getId).collect(Collectors.toSet());

            // 6. Measure 조회
            List<Measure> allMeasures = new ArrayList<>();
            if (!validModuleIds.isEmpty())
                allMeasures.addAll(measureRepository.findByModuleIdInAndUseYnTrue(new ArrayList<>(validModuleIds)));
            if (!validWorkstreamIds.isEmpty())
                allMeasures.addAll(
                        measureRepository.findByWorkstreamIdInAndUseYnTrue(new ArrayList<>(validWorkstreamIds)));
            if (!validProjectIds.isEmpty())
                allMeasures.addAll(measureRepository.findByProjectIdInAndUseYnTrue(new ArrayList<>(validProjectIds)));
            if (!validInitiativeIds.isEmpty())
                allMeasures.addAll(
                        measureRepository.findByInitiativeIdInAndUseYnTrue(new ArrayList<>(validInitiativeIds)));
            allMeasures = allMeasures.stream().distinct().collect(Collectors.toList()); // 중복 제거

            // 7. Map 구성 (Grouping)
            Map<Long, List<Folder>> childFoldersMap = allFolders.stream()
                    .filter(f -> f.getParentFolder() != null)
                    .collect(Collectors.groupingBy(f -> f.getParentFolder().getId()));

            Map<Long, List<Module>> modsByFolderMap = allModules.stream()
                    .filter(m -> m.getFolder() != null)
                    .collect(Collectors.groupingBy(m -> m.getFolder().getId()));

            Map<Long, List<Workstream>> workstreamsByModMap = allWorkstreams.stream()
                    .filter(w -> w.getModule() != null)
                    .collect(Collectors.groupingBy(w -> w.getModule().getId()));

            Map<Long, List<Project>> projectsByWorkstreamMap = allProjects.stream()
                    .filter(p -> p.getWorkstream() != null)
                    .collect(Collectors.groupingBy(p -> p.getWorkstream().getId()));

            // Workstream 하위 Initiative: workstream_id가 있고 project_id가 null인 것만 (직접 부모가
            // Workstream)
            Map<Long, List<Initiative>> initiativesByWorkstreamMap = allInitiatives.stream()
                    .filter(i -> i.getWorkstream() != null && i.getProject() == null)
                    .collect(Collectors.groupingBy(i -> i.getWorkstream().getId()));
            // Project 하위 Initiative: project_id가 있는 것만 (직접 부모가 Project)
            Map<Long, List<Initiative>> initiativesByProjectMap = allInitiatives.stream()
                    .filter(i -> i.getProject() != null)
                    .collect(Collectors.groupingBy(i -> i.getProject().getId()));

            Map<Long, List<Measure>> measuresByModMap = allMeasures.stream()
                    .filter(m -> m.getModule() != null)
                    .collect(Collectors.groupingBy(m -> m.getModule().getId()));
            Map<Long, List<Measure>> measuresByWorkstreamMap = allMeasures.stream()
                    .filter(m -> m.getWorkstream() != null)
                    .collect(Collectors.groupingBy(m -> m.getWorkstream().getId()));
            Map<Long, List<Measure>> measuresByProjectMap = allMeasures.stream()
                    .filter(m -> m.getProject() != null)
                    .collect(Collectors.groupingBy(m -> m.getProject().getId()));
            Map<Long, List<Measure>> measuresByInitiativeMap = allMeasures.stream()
                    .filter(m -> m.getInitiative() != null)
                    .collect(Collectors.groupingBy(m -> m.getInitiative().getId()));

            // 8. 노드 빌드
            NodeDto result = buildFolderNodeOptimized(
                    rootFolder,
                    childFoldersMap,
                    modsByFolderMap,
                    workstreamsByModMap,
                    projectsByWorkstreamMap,
                    initiativesByWorkstreamMap,
                    initiativesByProjectMap,
                    measuresByModMap,
                    measuresByWorkstreamMap,
                    measuresByProjectMap,
                    measuresByInitiativeMap);

            if (result == null) {
                throw new RuntimeException("Folder is not active (use_yn = false): " + folderId);
            }

            return result;
        } catch (Exception e) {
            log.error("Error in getHierarchyByFolderId: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to load hierarchy for folder " + folderId + ": " + e.getMessage(), e);
        }
    }

    /**
     * 최상위 폴더 목록만 조회 (하위 구조 없음)
     * Lazy Loading을 위한 최적화된 메서드
     * 삭제 후 최신 데이터를 보장하기 위해 새로운 트랜잭션에서 실행
     */
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public List<NodeDto> getTopLevelFoldersOnly() {
        // 영속성 컨텍스트 클리어하여 항상 최신 데이터 조회
        entityManager.clear();

        // FolderMetadata 대신 FolderRepository 직접 조회 (FolderMetadata 테이블 미사용 이슈 대응)
        List<Folder> topLevelFolders = folderRepository.findByLevelAndUseYnTrue(1);

        return topLevelFolders.stream()
                .map(f -> {
                    NodeDto node = new NodeDto();
                    node.setId(f.getId());
                    node.setName(f.getName());
                    node.setType("folder");
                    node.setLevel(f.getLevel());
                    node.setChildren(new ArrayList<>()); // 빈 children 리스트 (Lazy Loading)
                    return node;
                })
                .collect(Collectors.toList());
    }

    /**
     * Folder 노드 빌드 (재귀적으로 하위 구조 포함)
     */
    private NodeDto buildFolderNode(Folder folder) {
        // useYn = false인 폴더는 빌드하지 않음
        if (folder.getUseYn() == null || !folder.getUseYn()) {
            return null;
        }

        NodeDto node = new NodeDto(
                folder.getId(),
                folder.getName(),
                "folder",
                folder.getLevel());

        node.setFolderPath(folder.getFolderPath());

        // 하위 폴더들 조회 (useYn = true만)
        List<Folder> childFolders = folderRepository.findByParentFolderIdAndUseYnTrue(folder.getId());
        if (childFolders != null && !childFolders.isEmpty()) {
            List<NodeDto> childFolderNodes = childFolders.stream()
                    .map(this::buildFolderNode)
                    .filter(childNode -> childNode != null) // null인 경우 필터링 (이미 삭제된 폴더)
                    .collect(Collectors.toList());
            node.getChildren().addAll(childFolderNodes);
        }

        // 모듈들 조회 (useYn = true만)
        List<Module> mods = moduleRepository.findByFolderIdAndUseYnTrue(folder.getId());
        if (mods != null && !mods.isEmpty()) {
            List<NodeDto> modNodes = mods.stream()
                    .map(this::buildModNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(modNodes);
        }

        return node;
    }

    /**
     * Mod 노드 빌드
     */
    private NodeDto buildModNode(Module mod) {
        NodeDto node = new NodeDto(
                mod.getId(),
                mod.getName(),
                "module",
                2);

        // 워크스트림들 조회
        List<Workstream> workstreams = workstreamRepository.findByModuleIdAndUseYnTrue(mod.getId());
        if (workstreams != null && !workstreams.isEmpty()) {
            List<NodeDto> workstreamNodes = workstreams.stream()
                    .map(this::buildWorkstreamNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(workstreamNodes);
        }

        // Measure들 (모듈에 직접 연결된)
        List<Measure> measures = measureRepository.findByModuleIdAndUseYnTrue(mod.getId());
        if (measures != null && !measures.isEmpty()) {
            List<NodeDto> measureNodes = measures.stream()
                    .map(this::buildMeasureNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(measureNodes);
        }

        return node;
    }

    /**
     * Workstream 노드 빌드
     */
    private NodeDto buildWorkstreamNode(Workstream workstream) {
        NodeDto node = new NodeDto(
                workstream.getId(),
                workstream.getName(),
                "workstream",
                3);

        // 프로젝트들 조회
        List<Project> projects = projectRepository.findByWorkstreamIdAndUseYnTrue(workstream.getId());
        if (projects != null && !projects.isEmpty()) {
            List<NodeDto> projectNodes = projects.stream()
                    .map(this::buildProjectNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(projectNodes);
        }

        // Initiative들 조회
        List<Initiative> initiatives = initiativeRepository.findByWorkstreamIdAndUseYnTrue(workstream.getId());
        if (initiatives != null && !initiatives.isEmpty()) {
            List<NodeDto> initiativeNodes = initiatives.stream()
                    .map(this::buildInitiativeNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(initiativeNodes);
        }

        // Measure들 (워크스트림에 직접 연결된)
        List<Measure> measures = measureRepository.findByWorkstreamIdAndUseYnTrue(workstream.getId());
        if (measures != null && !measures.isEmpty()) {
            List<NodeDto> measureNodes = measures.stream()
                    .map(this::buildMeasureNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(measureNodes);
        }

        return node;
    }

    /**
     * Project 노드 빌드
     */
    private NodeDto buildProjectNode(Project project) {
        NodeDto node = new NodeDto(
                project.getId(),
                project.getName(),
                "project",
                4);

        // Initiative들 조회
        List<Initiative> initiatives = initiativeRepository.findByProjectIdAndUseYnTrue(project.getId());
        if (initiatives != null && !initiatives.isEmpty()) {
            List<NodeDto> initiativeNodes = initiatives.stream()
                    .map(this::buildInitiativeNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(initiativeNodes);
        }

        // Measure들 (프로젝트에 연결된)
        List<Measure> measures = measureRepository.findByProjectIdAndUseYnTrue(project.getId());
        if (measures != null && !measures.isEmpty()) {
            List<NodeDto> measureNodes = measures.stream()
                    .map(this::buildMeasureNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(measureNodes);
        }

        return node;
    }

    /**
     * Initiative 노드 빌드
     */
    private NodeDto buildInitiativeNode(Initiative initiative) {
        NodeDto node = new NodeDto(
                initiative.getId(),
                initiative.getName(),
                "initiative",
                4);

        // Measure들 (Initiative에 연결된)
        List<Measure> measures = measureRepository.findByInitiativeIdAndUseYnTrue(initiative.getId());
        if (measures != null && !measures.isEmpty()) {
            List<NodeDto> measureNodes = measures.stream()
                    .map(this::buildMeasureNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(measureNodes);
        }

        return node;
    }

    /**
     * Measure 노드 빌드
     */
    private NodeDto buildMeasureNode(Measure measure) {
        NodeDto node = new NodeDto(
                measure.getId(),
                measure.getName(),
                "measure",
                5);
        // Measure의 status code 추가
        if (measure.getGateLevel() != null) {
            node.setGateLevel(measure.getGateLevel().getStatusCode());
        }
        node.setHierarchyPath(measure.getHierarchyPath());

        return node;
    }

    /**
     * 노드 생성 (DTO 버전)
     */
    public NodeDto createNode(CreateNodeRequest request) {
        return createNode(
                request.getNodeType(),
                request.getName(),
                request.getDescription(),
                request.getParentId(),
                request.getParentType(),
                request.getCreatorId(),
                request.getModuleLeaderId(),
                request.getPmoId(),
                request.getControllerId(),
                request.getBoardCoachId(),
                request.getMeasureOwnerId());
    }

    /**
     * 생성 가능한 노드 타입 조회
     */
    public List<String> getCreatableTypes(String parentType) {
        List<String> types = new ArrayList<>();
        if (parentType == null || parentType.isEmpty()) {
            return types;
        }

        switch (parentType.toLowerCase()) {
            case "folder":
                types.add("Folder");
                types.add("Module");
                break;
            case "module":
                types.add("Workstream");
                types.add("Measure");
                break;
            case "workstream":
                types.add("Initiative");
                types.add("Project");
                break;
            case "project":
                types.add("Initiative");
                types.add("Measure");
                break;
            case "initiative":
                types.add("Measure");
                break;
            default:
                break;
        }
        return types;
    }

    /**
     * 노드 생성
     */
    public NodeDto createNode(String nodeType, String name, String description, Long parentId,
            String parentType, String creatorId, String moduleLeaderId, String pmoId, String controllerId,
            String boardCoachId, String measureOwnerId) {
        switch (nodeType.toLowerCase()) {
            case "folder":
                return createFolder(name, description, parentId, parentType, creatorId, pmoId);
            case "module":
                return createModule(name, description, parentId, parentType, creatorId, moduleLeaderId, pmoId, controllerId, boardCoachId);
            case "workstream":
                return createWorkstream(name, description, parentId, parentType, creatorId);
            case "project":
                return createProject(name, description, parentId, parentType, creatorId);
            case "initiative":
                return createInitiative(name, description, parentId, parentType, creatorId, moduleLeaderId, boardCoachId, pmoId, controllerId);
            case "measure":
                return createMeasure(name, description, parentId, parentType, creatorId, controllerId, boardCoachId, moduleLeaderId, measureOwnerId);
            default:
                throw new IllegalArgumentException("Unknown node type: " + nodeType);
        }
    }

    private NodeDto createFolder(String name, String description, Long parentId, String parentType,
            String creatorId, String pmoId) {
        Folder folder = new Folder();
        folder.setName(name);
        folder.setDescription(description);
        folder.setUseYn(true);
        folder.setSortOrder(0);

        // Creator 설정
        if (creatorId != null && !creatorId.trim().isEmpty()) {
            User creator = userRepository.findById(creatorId)
                    .orElseThrow(() -> new RuntimeException("Creator not found: " + creatorId));
            folder.setCreator(creator);
        }

        // parentId가 null이거나 0이면 최상위 폴더 (level 1)
        if (parentId != null && parentId > 0 && "folder".equals(parentType)) {
            Folder parentFolder = folderRepository.findById(parentId)
                    .orElseThrow(() -> new RuntimeException("Parent folder not found: " + parentId));

            // Root folder 아래에 folder level이 5 이상은 생성 불가
            int newLevel = parentFolder.getLevel() + 1;
            if (newLevel > 5) {
                throw new RuntimeException(
                        "Root folder 아래에 folder level은 최대 5까지만 생성할 수 있습니다. (현재: level " + newLevel + ")");
            }

            folder.setParentFolder(parentFolder);
            folder.setLevel(newLevel);
        } else {
            folder.setLevel(1);
            // 최상위 폴더인 경우에만 PMO 담당자 설정
            if (pmoId != null && !pmoId.trim().isEmpty()) {
                User pmo = userRepository.findById(pmoId)
                        .orElseThrow(() -> new RuntimeException("PMO not found: " + pmoId));
                folder.setFolderPmo(pmo);
            }
        }

        folder = folderRepository.save(folder);

        // [Performance] Path 및 Root 설정
        if (folder.getParentFolder() != null) {
            folder.setFolderPath(folder.getParentFolder().getFolderPath() + "/" + folder.getId());
            folder.setRootFolder(folder.getParentFolder().getRootFolder());
        } else {
            folder.setFolderPath("/" + folder.getId());
            folder.setRootFolder(folder);
        }

        // Hash 계산
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(folder.getFolderPath().getBytes());
        folder.setFolderPathHash(crc.getValue());

        folder = folderRepository.save(folder);

        return buildFolderNode(folder);
    }

    private NodeDto createModule(String name, String description, Long parentId, String parentType,
            String creatorId, String moduleLeaderId, String pmoId, String controllerId, String boardCoachId) {
        Module mod = new Module();
        mod.setName(name);
        mod.setDescription(description);
        mod.setUseYn(true); // use_yn을 1(true)로 설정

        // Creator 설정
        if (creatorId != null && !creatorId.trim().isEmpty()) {
            User creator = userRepository.findById(creatorId)
                    .orElseThrow(() -> new RuntimeException("Creator not found: " + creatorId));
            mod.setCreator(creator);
        }

        // Module Leader 설정 (User 엔티티 - leader_id 컬럼)
        if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
            User moduleLeader = userRepository.findById(moduleLeaderId)
                    .orElseThrow(() -> new RuntimeException("Module Leader not found: " + moduleLeaderId));
            mod.setModuleLeader(moduleLeader);
        }

        // 승인권자 ID 필드 설정 (String - module_leader_id, board_coach_id, pmo_id, controller_id 컬럼)
        if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
            mod.setModuleLeaderId(moduleLeaderId.trim());
        }
        if (boardCoachId != null && !boardCoachId.trim().isEmpty()) {
            mod.setBoardCoachId(boardCoachId.trim());
        }
        if (pmoId != null && !pmoId.trim().isEmpty()) {
            mod.setPmoId(pmoId.trim());
        }
        if (controllerId != null && !controllerId.trim().isEmpty()) {
            mod.setControllerId(controllerId.trim());
        }

        if ("folder".equals(parentType)) {
            Folder folder = folderRepository.findById(parentId)
                    .orElseThrow(() -> new RuntimeException("Parent folder not found: " + parentId));
            mod.setFolder(folder);
        } else {
            throw new IllegalArgumentException("Module can only be created under folder");
        }

        mod = moduleRepository.save(mod);
        return buildModNode(mod);
    }

    private NodeDto createWorkstream(String name, String description, Long parentId, String parentType,
            String creatorId) {
        Workstream workstream = new Workstream();
        workstream.setName(name);
        workstream.setDescription(description);

        // Creator 설정
        if (creatorId != null && !creatorId.trim().isEmpty()) {
            User creator = userRepository.findById(creatorId)
                    .orElseThrow(() -> new RuntimeException("Creator not found: " + creatorId));
            workstream.setCreator(creator);
        }

        if ("module".equals(parentType)) {
            Module mod = moduleRepository.findById(parentId)
                    .orElseThrow(() -> new RuntimeException("Parent module not found: " + parentId));
            workstream.setModule(mod);
        } else {
            throw new IllegalArgumentException("Workstream can only be created under module");
        }

        workstream = workstreamRepository.save(workstream);
        return buildWorkstreamNode(workstream);
    }

    private NodeDto createProject(String name, String description, Long parentId, String parentType,
            String creatorId) {
        Project project = new Project();
        project.setName(name);
        project.setDescription(description);

        // Creator 설정
        if (creatorId != null && !creatorId.trim().isEmpty()) {
            User creator = userRepository.findById(creatorId)
                    .orElseThrow(() -> new RuntimeException("Creator not found: " + creatorId));
            project.setCreator(creator);
        }

        if ("workstream".equals(parentType)) {
            Workstream workstream = workstreamRepository.findById(parentId)
                    .orElseThrow(() -> new RuntimeException("Parent workstream not found: " + parentId));
            project.setWorkstream(workstream);
        } else {
            throw new IllegalArgumentException("Project can only be created under workstream");
        }

        project = projectRepository.save(project);
        return buildProjectNode(project);
    }

    private NodeDto createInitiative(String name, String description, Long parentId, String parentType,
            String creatorId, String moduleLeaderId, String boardCoachId, String pmoId, String controllerId) {
        Initiative initiative = new Initiative();
        initiative.setName(name);
        initiative.setDescription(description);

        // Creator 설정
        if (creatorId != null && !creatorId.trim().isEmpty()) {
            User creator = userRepository.findById(creatorId)
                    .orElseThrow(() -> new RuntimeException("Creator not found: " + creatorId));
            initiative.setCreator(creator);
        }

        // 승인권자 ID 필드 설정 (String - module_leader_id, board_coach_id, pmo_id, controller_id 컬럼)
        if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
            initiative.setModuleLeaderId(moduleLeaderId.trim());
        }
        if (boardCoachId != null && !boardCoachId.trim().isEmpty()) {
            initiative.setBoardCoachId(boardCoachId.trim());
        }
        if (pmoId != null && !pmoId.trim().isEmpty()) {
            initiative.setPmoId(pmoId.trim());
        }
        if (controllerId != null && !controllerId.trim().isEmpty()) {
            initiative.setControllerId(controllerId.trim());
        }

        if ("workstream".equals(parentType)) {
            Workstream workstream = workstreamRepository.findById(parentId)
                    .orElseThrow(() -> new RuntimeException("Parent workstream not found: " + parentId));
            initiative.setWorkstream(workstream);
            // workstream_id만 저장 (직접 부모)
        } else if ("project".equals(parentType)) {
            Project project = projectRepository.findById(parentId)
                    .orElseThrow(() -> new RuntimeException("Parent project not found: " + parentId));
            initiative.setProject(project);
            // project_id만 저장 (직접 부모)
            // workstream_id는 저장하지 않음 - Project를 통해 접근 가능하므로 중복 저장 불필요
        } else {
            throw new IllegalArgumentException(
                    "Initiative can only be created under workstream or project");
        }

        initiative = initiativeRepository.save(initiative);
        return buildInitiativeNode(initiative);
    }

    private NodeDto createMeasure(String name, String description, Long parentId, String parentType,
            String creatorId, String controllerId, String boardCoachId, String moduleLeaderId, String measureOwnerId) {
        System.out
                .println("createMeasure called with: measureName=" + name + ", measureOwner=" + measureOwnerId + ", moduleLeaderId=" + moduleLeaderId + ", controllerId=" + controllerId + ", boardCoachId=" + boardCoachId);
        Measure measure = new Measure();
        measure.setName(name);
        measure.setDescription(description);

        // Controller 설정
        if (controllerId != null && !controllerId.trim().isEmpty()) {
            measure.setControllerId(controllerId.trim());
        }

        // Board Coach 설정
        if (boardCoachId != null && !boardCoachId.trim().isEmpty()) {
            measure.setBoardCoachId(boardCoachId.trim());
        }

        // Measure는 최초 생성 시 status code를 0으로 설정 (초기 상태)
        CommonMeasureStatus initialStatus = commonMeasureStatusRepository.findByStatusCode(0)
                .orElseThrow(() -> new RuntimeException("Initial measure status (code 0) not found"));
        measure.setGateLevel(initialStatus);

        // Measure ID 임시 설정 (저장 후 ID 발급받아 재설정)
        measure.setMeasureId("TEMP-" + System.currentTimeMillis());

        // Creator 설정
        User creator = null;
        if (creatorId != null && !creatorId.trim().isEmpty()) {
            creator = userRepository.findById(creatorId)
                    .orElseThrow(() -> new RuntimeException("Creator not found: " + creatorId));
            measure.setCreator(creator);
        } else {
            // 기본 사용자 설정 (필요시 수정)
            throw new IllegalArgumentException("Creator ID is required for Measure creation");
        }

        // Measure Owner 설정 (파라미터로 전달된 경우 사용, 없으면 creator 사용)
        if (measureOwnerId != null && !measureOwnerId.trim().isEmpty()) {
            measure.setMeasureOwner(measureOwnerId);
        } else if (creator != null) {
            measure.setMeasureOwner(creator.getId());
        }

        // parentId나 parentType이 없는 경우 Unclassified 폴더와 모듈 자동 생성
        if (parentId == null || parentType == null || parentType.trim().isEmpty()) {
            // 1. Root Folder 찾기 (첫 번째 root folder 사용)
            List<Folder> rootFolders = folderRepository.findByParentFolderIsNullAndUseYnTrue();
            if (rootFolders.isEmpty()) {
                throw new RuntimeException("No root folder found. Please create a root folder first.");
            }
            Folder rootFolder = rootFolders.get(0);

            // 2. Unclassified Folder 찾기 또는 생성
            Folder unclassifiedFolder = folderRepository
                    .findByParentFolderIdAndNameAndUseYnTrue(rootFolder.getId(), "Unclassified")
                    .orElseGet(() -> {
                        int newLevel = rootFolder.getLevel() != null ? rootFolder.getLevel() + 1 : 1;
                        if (newLevel > 5) {
                            throw new RuntimeException(
                                    "Root folder 아래에 folder level은 최대 5까지만 생성할 수 있습니다. (현재: level " + newLevel + ")");
                        }

                        Folder newFolder = new Folder();
                        newFolder.setName("Unclassified");
                        newFolder.setParentFolder(rootFolder);
                        newFolder.setRootFolder(rootFolder);
                        newFolder.setLevel(newLevel);
                        newFolder.setUseYn(true);
                        newFolder.setRegisteredDate(LocalDateTime.now());
                        newFolder.setModifiedDate(LocalDateTime.now());

                        Folder saved = folderRepository.save(newFolder);

                        // Folder Path 설정
                        String parentPath = rootFolder.getFolderPath();
                        if (parentPath == null || parentPath.trim().isEmpty()) {
                            parentPath = "/" + rootFolder.getId();
                        }
                        saved.setFolderPath(parentPath + "/" + saved.getId());
                        return folderRepository.save(saved);
                    });

            // 3. Unclassified Module 찾기 또는 생성
            Module unclassifiedModule = moduleRepository
                    .findByFolderIdAndNameAndUseYnTrue(unclassifiedFolder.getId(), "Unclassified")
                    .orElseGet(() -> {
                        Module newModule = new Module();
                        newModule.setName("Unclassified");
                        newModule.setDescription("Unclassified module for measures without specific parent");
                        newModule.setFolder(unclassifiedFolder);
                        newModule.setUseYn(true);
                        newModule.setRegisteredDate(LocalDateTime.now());
                        newModule.setModifiedDate(LocalDateTime.now());
                        return moduleRepository.save(newModule);
                    });

            // 4. Unclassified Module 아래에 Measure 생성
            measure.setModule(unclassifiedModule);
            if (unclassifiedModule.getModuleLeader() != null) {
                measure.setModuleLeaderId(unclassifiedModule.getModuleLeader().getId());
            }
            // parentType과 parentId를 설정하여 이후 로직에서 사용
            parentType = "module";
            parentId = unclassifiedModule.getId();
        }

        // parentType과 parentId를 final 변수로 복사 (lambda 표현식에서 사용하기 위해)
        final String finalParentType = parentType;
        final Long finalParentId = parentId;

        if ("module".equals(finalParentType)) {
            // Module와 moduleLeader를 함께 로드
            Module mod = moduleRepository.findByIdWithModuleLeader(finalParentId)
                    .orElseThrow(() -> new RuntimeException("Parent module not found: " + finalParentId));
            measure.setModule(mod);

            // Module Leader ID 설정 (파라미터로 전달된 경우 사용, 없으면 parent module의 moduleLeader 사용)
            if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
                measure.setModuleLeaderId(moduleLeaderId);
            } else if (mod.getModuleLeader() != null) {
                measure.setModuleLeaderId(mod.getModuleLeader().getId());
            }
        } else if ("workstream".equals(finalParentType)) {
            Workstream workstream = workstreamRepository.findById(finalParentId)
                    .orElseThrow(() -> new RuntimeException("Parent workstream not found: " + finalParentId));
            measure.setWorkstream(workstream);
            // Module Leader ID 설정 (파라미터로 전달된 경우 사용, 없으면 parent workstream의 module에서 가져옴)
            if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
                measure.setModuleLeaderId(moduleLeaderId);
            } else {
                Module mod = workstream.getModule();
                if (mod != null && mod.getModuleLeader() != null) {
                    measure.setModuleLeaderId(mod.getModuleLeader().getId());
                }
            }
        } else if ("project".equals(finalParentType)) {
            Project project = projectRepository.findById(finalParentId)
                    .orElseThrow(() -> new RuntimeException("Parent project not found: " + finalParentId));
            measure.setProject(project);
            // Module Leader ID 설정 (파라미터로 전달된 경우 사용, 없으면 parent project의 workstream의 module에서 가져옴)
            if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
                measure.setModuleLeaderId(moduleLeaderId);
            } else {
                Workstream ws = project.getWorkstream();
                if (ws != null) {
                    Module mod = ws.getModule();
                    if (mod != null && mod.getModuleLeader() != null) {
                        measure.setModuleLeaderId(mod.getModuleLeader().getId());
                    }
                }
            }
        } else if ("initiative".equals(finalParentType)) {
            Initiative initiative = initiativeRepository.findById(finalParentId)
                    .orElseThrow(() -> new RuntimeException("Parent initiative not found: " + finalParentId));
            measure.setInitiative(initiative);
            // Module Leader ID 설정 (파라미터로 전달된 경우 사용, 없으면 parent initiative의 상위 계층에서 가져옴)
            if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
                measure.setModuleLeaderId(moduleLeaderId);
            } else {
                // Initiative의 상위 계층에서 Module 찾기
                Module mod = null;
                if (initiative.getProject() != null) {
                    Workstream ws = initiative.getProject().getWorkstream();
                    if (ws != null) {
                        mod = ws.getModule();
                    }
                } else if (initiative.getWorkstream() != null) {
                    mod = initiative.getWorkstream().getModule();
                }
                if (mod != null && mod.getModuleLeader() != null) {
                    measure.setModuleLeaderId(mod.getModuleLeader().getId());
                }
            }
        } else {
            throw new IllegalArgumentException(
                    "Measure can only be created under module, workstream, project, or initiative");
        }

        // [Performance] Path 및 Root 설정
        StringBuilder pathBuilder = new StringBuilder();
        Folder folder = null;

        if ("module".equals(finalParentType)) {
            Module mod = measure.getModule();
            pathBuilder.insert(0, "/" + mod.getId());
            folder = mod.getFolder();
        } else if ("workstream".equals(finalParentType)) {
            Workstream ws = measure.getWorkstream();
            pathBuilder.insert(0, "/" + ws.getId());
            Module mod = ws.getModule();
            pathBuilder.insert(0, "/" + mod.getId());
            folder = mod.getFolder();
        } else if ("project".equals(finalParentType)) {
            Project p = measure.getProject();
            pathBuilder.insert(0, "/" + p.getId());
            Workstream ws = p.getWorkstream();
            pathBuilder.insert(0, "/" + ws.getId());
            Module mod = ws.getModule();
            pathBuilder.insert(0, "/" + mod.getId());
            folder = mod.getFolder();
        } else if ("initiative".equals(finalParentType)) {
            Initiative ini = measure.getInitiative();
            pathBuilder.insert(0, "/" + ini.getId());
            if (ini.getProject() != null) {
                Project p = ini.getProject();
                pathBuilder.insert(0, "/" + p.getId());
                Workstream ws = p.getWorkstream();
                pathBuilder.insert(0, "/" + ws.getId());
                Module mod = ws.getModule();
                pathBuilder.insert(0, "/" + mod.getId());
                folder = mod.getFolder();
            } else {
                Workstream ws = ini.getWorkstream();
                pathBuilder.insert(0, "/" + ws.getId());
                Module mod = ws.getModule();
                pathBuilder.insert(0, "/" + mod.getId());
                folder = mod.getFolder();
            }
        }

        if (folder != null) {
            // folderPath가 있는 경우에만 결합
            String folderPath = folder.getFolderPath();
            if (folderPath != null) {
                pathBuilder.insert(0, folderPath);
            }
            measure.setHierarchyPath(pathBuilder.toString());
            measure.setRootFolder(folder.getRootFolder());
            measure.setFolderDepth(folder.getLevel());

            // Hash 계산
            java.util.zip.CRC32 crc = new java.util.zip.CRC32();
            crc.update(pathBuilder.toString().getBytes());
            measure.setHierarchyPathHash(crc.getValue());
        }
        measure = measureRepository.save(measure);

        // ID 발급 후 Measure ID 재설정 (M-000001 형식, 6자리)
        String finalMeasureId = String.format("M-%06d",
                measure.getId());
        String oldMeasureId = measure.getMeasureId();
        measure.setMeasureId(finalMeasureId);
        measure = measureRepository.save(measure);

        // Audit 로그 저장 (Measure INSERT)
        try {
            auditService.logChange("node_measures", measure.getId(), "id",
                    null, measure.getId(), "INSERT", creatorId);
            auditService.logChange("node_measures", measure.getId(), "name",
                    null, measure.getName(), "INSERT", creatorId);
            auditService.logChange("node_measures", measure.getId(), "measure_id",
                    oldMeasureId, finalMeasureId, "UPDATE", creatorId);
            if (measure.getMeasureOwner() != null) {
                auditService.logChange("node_measures", measure.getId(), "measure_owner",
                        null, measure.getMeasureOwner(), "INSERT", creatorId);
            }
            if (measure.getModuleLeaderId() != null) {
                auditService.logChange("node_measures", measure.getId(), "module_leader_id",
                        null, measure.getModuleLeaderId(), "INSERT", creatorId);
            }
            if (measure.getControllerId() != null) {
                auditService.logChange("node_measures", measure.getId(), "controller_id",
                        null, measure.getControllerId(), "INSERT", creatorId);
            }
            if (measure.getBoardCoachId() != null) {
                auditService.logChange("node_measures", measure.getId(), "board_coach_id",
                        null, measure.getBoardCoachId(), "INSERT", creatorId);
            }
            if (measure.getPmoId() != null) {
                auditService.logChange("node_measures", measure.getId(), "pmo_id",
                        null, measure.getPmoId(), "INSERT", creatorId);
            }
            auditService.logChange("node_measures", measure.getId(), "gate_level",
                    null, measure.getGateLevel() != null ? measure.getGateLevel().getStatusCode() : null, "INSERT", creatorId);
        } catch (Exception e) {
            log.error("[createMeasure] Failed to save audit log: {}", e.getMessage(), e);
            // Audit 로그 실패는 메인 로직에 영향을 주지 않도록 예외를 무시
        }

        return

        buildMeasureNode(measure);
    }

    /**
     * 부모 노드 타입에 따라 생성 가능한 노드 타입 목록 반환
     */
    /**
     * 노드 이동
     */
    public NodeDto moveNode(Long nodeId, String nodeType, Long newParentId, String newParentType) {
        // 노드 생성 규칙 확인
        List<String> creatableTypes = getCreatableNodeTypes(newParentType);
        if (!creatableTypes.contains(nodeType.toLowerCase())) {
            throw new IllegalArgumentException("Cannot move " + nodeType + " under " + newParentType);
        }

        switch (nodeType.toLowerCase()) {
            case "folder":
                return moveFolder(nodeId, newParentId, newParentType);
            case "module":
                return moveModule(nodeId, newParentId, newParentType);
            case "workstream":
                return moveWorkstream(nodeId, newParentId, newParentType);
            case "project":
                return moveProject(nodeId, newParentId, newParentType);
            case "initiative":
                return moveInitiative(nodeId, newParentId, newParentType);
            case "measure":
                return moveMeasure(nodeId, newParentId, newParentType);
            default:
                throw new IllegalArgumentException("Unknown node type: " + nodeType);
        }
    }

    private NodeDto moveFolder(Long folderId, Long newParentId, String newParentType) {
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found: " + folderId));

        String oldPath = folder.getFolderPath();
        Long oldRootId = (folder.getRootFolder() != null) ? folder.getRootFolder().getId() : null;
        Integer oldLevel = folder.getLevel();

        Folder newParent = null;
        if (newParentId != null && newParentId > 0 && "folder".equals(newParentType)) {
            newParent = folderRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent folder not found: " + newParentId));

            // 자기 자신의 하위로 이동하는 것 방지
            if (isDescendantFolder(newParent, folderId)) {
                throw new IllegalArgumentException("Cannot move folder into its own descendant");
            }

            // Root folder 아래에 folder level이 5 이상은 생성 불가
            int newLevel = newParent.getLevel() + 1;
            if (newLevel > 5) {
                throw new RuntimeException(
                        "Root folder 아래에 folder level은 최대 5까지만 생성할 수 있습니다. (현재: level " + newLevel + ")");
            }

            folder.setParentFolder(newParent);
            folder.setLevel(newLevel);
        } else {
            // 최상위로 이동
            folder.setParentFolder(null);
            folder.setLevel(1);
        }

        // [Performance] Path 및 Root 재계산
        String newPath;
        Folder newRoot;

        if (newParent != null) {
            newPath = newParent.getFolderPath() + "/" + folder.getId();
            newRoot = newParent.getRootFolder();
        } else {
            newPath = "/" + folder.getId();
            newRoot = folder;
        }

        folder.setFolderPath(newPath);
        folder.setRootFolder(newRoot);

        // Hash 계산
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        crc.update(newPath.getBytes());
        folder.setFolderPathHash(crc.getValue());

        folder = folderRepository.save(folder);

        // [Performance] 하위 폴더 및 Measure 일괄 업데이트
        // 1. 하위 폴더 Path 및 Root 업데이트
        if (oldPath != null) {
            String oldPrefix = oldPath + "/";
            String newPrefix = newPath + "/";

            // Path 업데이트
            folderRepository.updateFolderPathPrefix(oldPrefix, newPrefix);

            // Root 업데이트 (Root가 변경된 경우에만)
            if (newRoot != null && oldRootId != null && !newRoot.getId().equals(oldRootId)) {
                folderRepository.updateRootFolderIdByPathPrefix(newPrefix, newRoot.getId());
                // Measure Root 업데이트
                measureRepository.updateRootFolderIdByHierarchyPathPrefix(newPrefix, newRoot.getId());
            }

            // Measure Path 및 Depth 업데이트
            int depthDelta = folder.getLevel() - oldLevel;
            measureRepository.updateHierarchyPathPrefixAndDepth(oldPrefix, newPrefix, depthDelta);
        }

        return buildFolderNode(folder);
    }

    private NodeDto moveModule(Long moduleId, Long newParentId, String newParentType) {
        Module mod = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("Module not found: " + moduleId));

        if ("folder".equals(newParentType)) {
            Folder folder = folderRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent folder not found: " + newParentId));
            mod.setFolder(folder);
        } else {
            throw new IllegalArgumentException("Module can only be moved under folder");
        }

        mod = moduleRepository.save(mod);
        return buildModNode(mod);
    }

    private NodeDto moveWorkstream(Long workstreamId, Long newParentId, String newParentType) {
        Workstream workstream = workstreamRepository.findById(workstreamId)
                .orElseThrow(() -> new RuntimeException("Workstream not found: " + workstreamId));

        if ("module".equals(newParentType)) {
            Module mod = moduleRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent module not found: " + newParentId));
            workstream.setModule(mod);
        } else {
            throw new IllegalArgumentException("Workstream can only be moved under module");
        }

        workstream = workstreamRepository.save(workstream);
        return buildWorkstreamNode(workstream);
    }

    private NodeDto moveProject(Long projectId, Long newParentId, String newParentType) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found: " + projectId));

        if ("workstream".equals(newParentType)) {
            Workstream workstream = workstreamRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent workstream not found: " + newParentId));
            project.setWorkstream(workstream);
        } else {
            throw new IllegalArgumentException("Project can only be moved under workstream");
        }

        project = projectRepository.save(project);
        return buildProjectNode(project);
    }

    private NodeDto moveInitiative(Long initiativeId, Long newParentId, String newParentType) {
        Initiative initiative = initiativeRepository.findById(initiativeId)
                .orElseThrow(() -> new RuntimeException("Initiative not found: " + initiativeId));

        if ("workstream".equals(newParentType)) {
            Workstream workstream = workstreamRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent workstream not found: " + newParentId));
            initiative.setWorkstream(workstream);
            initiative.setProject(null);
            // workstream_id만 저장 (직접 부모)
        } else if ("project".equals(newParentType)) {
            Project project = projectRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent project not found: " + newParentId));
            initiative.setProject(project);
            initiative.setWorkstream(null);
            // project_id만 저장 (직접 부모)
            // workstream_id는 저장하지 않음 - Project를 통해 접근 가능하므로 중복 저장 불필요
        } else {
            throw new IllegalArgumentException("Initiative can only be moved under workstream or project");
        }

        initiative = initiativeRepository.save(initiative);
        return buildInitiativeNode(initiative);
    }

    private NodeDto moveMeasure(Long measureId, Long newParentId, String newParentType) {
        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        Folder folder = null;
        StringBuilder pathBuilder = new StringBuilder();

        if ("module".equals(newParentType)) {
            Module mod = moduleRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent module not found: " + newParentId));
            measure.setModule(mod);
            measure.setWorkstream(null);
            measure.setProject(null);
            measure.setInitiative(null);

            pathBuilder.insert(0, "/" + mod.getId());
            folder = mod.getFolder();

        } else if ("workstream".equals(newParentType)) {
            Workstream workstream = workstreamRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent workstream not found: " + newParentId));
            measure.setWorkstream(workstream);
            measure.setModule(null);
            measure.setProject(null);
            measure.setInitiative(null);

            pathBuilder.insert(0, "/" + workstream.getId());
            Module mod = workstream.getModule();
            pathBuilder.insert(0, "/" + mod.getId());
            folder = mod.getFolder();

        } else if ("project".equals(newParentType)) {
            Project project = projectRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent project not found: " + newParentId));
            measure.setProject(project);
            measure.setModule(null);
            measure.setWorkstream(null);
            measure.setInitiative(null);

            pathBuilder.insert(0, "/" + project.getId());
            Workstream ws = project.getWorkstream();
            pathBuilder.insert(0, "/" + ws.getId());
            Module mod = ws.getModule();
            pathBuilder.insert(0, "/" + mod.getId());
            folder = mod.getFolder();

        } else if ("initiative".equals(newParentType)) {
            Initiative initiative = initiativeRepository.findById(newParentId)
                    .orElseThrow(() -> new RuntimeException("Parent initiative not found: " + newParentId));
            measure.setInitiative(initiative);
            measure.setProject(null);
            measure.setModule(null);
            measure.setWorkstream(null);

            pathBuilder.insert(0, "/" + initiative.getId());
            if (initiative.getProject() != null) {
                Project p = initiative.getProject();
                pathBuilder.insert(0, "/" + p.getId());
                Workstream ws = p.getWorkstream();
                pathBuilder.insert(0, "/" + ws.getId());
                Module mod = ws.getModule();
                pathBuilder.insert(0, "/" + mod.getId());
                folder = mod.getFolder();
            } else {
                Workstream ws = initiative.getWorkstream();
                pathBuilder.insert(0, "/" + ws.getId());
                Module mod = ws.getModule();
                pathBuilder.insert(0, "/" + mod.getId());
                folder = mod.getFolder();
            }
        } else {
            throw new IllegalArgumentException(
                    "Measure can only be moved under module, workstream, project or initiative");
        }

        if (folder != null) {
            String folderPath = folder.getFolderPath();
            if (folderPath != null) {
                pathBuilder.insert(0, folderPath);
            }
            measure.setHierarchyPath(pathBuilder.toString());
            measure.setRootFolder(folder.getRootFolder());
            measure.setFolderDepth(folder.getLevel());

            java.util.zip.CRC32 crc = new java.util.zip.CRC32();
            crc.update(pathBuilder.toString().getBytes());
            measure.setHierarchyPathHash(crc.getValue());
        }

        measure = measureRepository.save(measure);
        return buildMeasureNode(measure);
    }

    /**
     * 노드 이름 변경
     */
    public NodeDto renameNode(Long nodeId, String nodeType, String newName) {
        switch (nodeType.toLowerCase()) {
            case "folder":
                return renameFolder(nodeId, newName);
            case "module":
                return renameModule(nodeId, newName);
            case "workstream":
                return renameWorkstream(nodeId, newName);
            case "project":
                return renameProject(nodeId, newName);
            case "initiative":
                return renameInitiative(nodeId, newName);
            case "measure":
                return renameMeasure(nodeId, newName);
            default:
                throw new IllegalArgumentException("Unknown node type: " + nodeType);
        }
    }

    private NodeDto renameFolder(Long folderId, String newName) {
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found: " + folderId));
        folder.setName(newName);
        folder = folderRepository.save(folder);
        return buildFolderNode(folder);
    }

    private NodeDto renameModule(Long moduleId, String newName) {
        Module mod = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("Module not found: " + moduleId));
        mod.setName(newName);
        mod = moduleRepository.save(mod);
        return buildModNode(mod);
    }

    private NodeDto renameWorkstream(Long workstreamId, String newName) {
        Workstream workstream = workstreamRepository.findById(workstreamId)
                .orElseThrow(() -> new RuntimeException("Workstream not found: " + workstreamId));
        workstream.setName(newName);
        workstream = workstreamRepository.save(workstream);
        return buildWorkstreamNode(workstream);
    }

    private NodeDto renameProject(Long projectId, String newName) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found: " + projectId));
        project.setName(newName);
        project = projectRepository.save(project);
        return buildProjectNode(project);
    }

    private NodeDto renameInitiative(Long initiativeId, String newName) {
        Initiative initiative = initiativeRepository.findById(initiativeId)
                .orElseThrow(() -> new RuntimeException("Initiative not found: " + initiativeId));
        initiative.setName(newName);
        initiative = initiativeRepository.save(initiative);
        return buildInitiativeNode(initiative);
    }

    private NodeDto renameMeasure(Long measureId, String newName) {
        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));
        measure.setName(newName);
        measure = measureRepository.save(measure);
        return buildMeasureNode(measure);
    }

    /**
     * 노드 정보 업데이트 (이름, 설명, 승인권자 등)
     */
    public NodeDto updateNode(UpdateNodeRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("UpdateNodeRequest cannot be null");
        }
        if (request.getNodeId() == null) {
            throw new IllegalArgumentException("Node ID cannot be null");
        }
        if (request.getNodeType() == null || request.getNodeType().trim().isEmpty()) {
            throw new IllegalArgumentException("Node type cannot be null or empty");
        }
        
        switch (request.getNodeType().toLowerCase()) {
            case "folder":
                return updateFolder(request);
            case "module":
                return updateModule(request);
            case "workstream":
                return updateWorkstream(request);
            case "project":
                return updateProject(request);
            case "initiative":
                return updateInitiative(request);
            case "measure":
                return updateMeasure(request);
            default:
                throw new IllegalArgumentException("Unknown node type: " + request.getNodeType());
        }
    }

    private NodeDto updateFolder(UpdateNodeRequest request) {
        Folder folder = folderRepository.findById(request.getNodeId())
                .orElseThrow(() -> new RuntimeException("Folder not found: " + request.getNodeId()));

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            folder.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            String desc = request.getDescription().trim();
            folder.setDescription(desc.isEmpty() ? null : desc);
        }
        // folder_pmo_id는 최상위 폴더용 (기존 로직 유지)
        if (request.getPmoId() != null) {
            String pmoId = request.getPmoId().trim();
            if (!pmoId.isEmpty()) {
                User pmo = userRepository.findById(pmoId)
                        .orElseThrow(() -> new RuntimeException("PMO not found: " + pmoId));
                folder.setFolderPmo(pmo);
            } else {
                // 빈 문자열인 경우 PMO 제거
                folder.setFolderPmo(null);
            }
        }
        
        // 승인자 ID 필드 설정 (String - controller_id, module_leader_id, board_coach_id, pmo_id 컬럼)
        if (request.getControllerId() != null) {
            String controllerId = request.getControllerId().trim();
            folder.setControllerId(controllerId.isEmpty() ? null : controllerId);
        }
        if (request.getModuleLeaderId() != null) {
            String moduleLeaderId = request.getModuleLeaderId().trim();
            folder.setModuleLeaderId(moduleLeaderId.isEmpty() ? null : moduleLeaderId);
        }
        if (request.getBoardCoachId() != null) {
            String boardCoachId = request.getBoardCoachId().trim();
            folder.setBoardCoachId(boardCoachId.isEmpty() ? null : boardCoachId);
        }
        // pmo_id는 승인자용 (folder_pmo_id와 별개)
        if (request.getPmoId() != null) {
            String pmoId = request.getPmoId().trim();
            folder.setPmoId(pmoId.isEmpty() ? null : pmoId);
        }

        folder = folderRepository.save(folder);
        return buildFolderNode(folder);
    }

    private NodeDto updateModule(UpdateNodeRequest request) {
        Module mod = moduleRepository.findById(request.getNodeId())
                .orElseThrow(() -> new RuntimeException("Module not found: " + request.getNodeId()));

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            mod.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            String desc = request.getDescription().trim();
            mod.setDescription(desc.isEmpty() ? null : desc);
        }
        // Module Leader 설정 (User 엔티티 - leader_id 컬럼)
        if (request.getModuleLeaderId() != null) {
            String moduleLeaderId = request.getModuleLeaderId().trim();
            if (!moduleLeaderId.isEmpty()) {
                User moduleLeader = userRepository.findById(moduleLeaderId)
                        .orElseThrow(() -> new RuntimeException("Module Leader not found: " + moduleLeaderId));
                mod.setModuleLeader(moduleLeader);
                mod.setModuleLeaderId(moduleLeaderId);
            } else {
                // 빈 문자열인 경우 Module Leader 제거
                mod.setModuleLeader(null);
                mod.setModuleLeaderId(null);
            }
        }
        
        // 승인권자 ID 필드 설정 (String - board_coach_id, pmo_id, controller_id 컬럼)
        if (request.getBoardCoachId() != null) {
            String boardCoachId = request.getBoardCoachId().trim();
            mod.setBoardCoachId(boardCoachId.isEmpty() ? null : boardCoachId);
        }
        if (request.getPmoId() != null) {
            String pmoId = request.getPmoId().trim();
            mod.setPmoId(pmoId.isEmpty() ? null : pmoId);
        }
        if (request.getControllerId() != null) {
            String controllerId = request.getControllerId().trim();
            mod.setControllerId(controllerId.isEmpty() ? null : controllerId);
        }

        mod = moduleRepository.save(mod);
        return buildModNode(mod);
    }

    private NodeDto updateWorkstream(UpdateNodeRequest request) {
        Workstream workstream = workstreamRepository.findById(request.getNodeId())
                .orElseThrow(() -> new RuntimeException("Workstream not found: " + request.getNodeId()));

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            workstream.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            String desc = request.getDescription().trim();
            workstream.setDescription(desc.isEmpty() ? null : desc);
        }
        
        // 승인자 ID 필드 설정 (String - module_leader_id, board_coach_id, pmo_id, controller_id 컬럼)
        if (request.getModuleLeaderId() != null) {
            String moduleLeaderId = request.getModuleLeaderId().trim();
            workstream.setModuleLeaderId(moduleLeaderId.isEmpty() ? null : moduleLeaderId);
        }
        if (request.getBoardCoachId() != null) {
            String boardCoachId = request.getBoardCoachId().trim();
            workstream.setBoardCoachId(boardCoachId.isEmpty() ? null : boardCoachId);
        }
        if (request.getPmoId() != null) {
            String pmoId = request.getPmoId().trim();
            workstream.setPmoId(pmoId.isEmpty() ? null : pmoId);
        }
        if (request.getControllerId() != null) {
            String controllerId = request.getControllerId().trim();
            workstream.setControllerId(controllerId.isEmpty() ? null : controllerId);
        }

        workstream = workstreamRepository.save(workstream);
        return buildWorkstreamNode(workstream);
    }

    private NodeDto updateProject(UpdateNodeRequest request) {
        Project project = projectRepository.findById(request.getNodeId())
                .orElseThrow(() -> new RuntimeException("Project not found: " + request.getNodeId()));

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            project.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            String desc = request.getDescription().trim();
            project.setDescription(desc.isEmpty() ? null : desc);
        }
        
        // 승인자 ID 필드 설정 (String - module_leader_id, board_coach_id, pmo_id, controller_id 컬럼)
        if (request.getModuleLeaderId() != null) {
            String moduleLeaderId = request.getModuleLeaderId().trim();
            project.setModuleLeaderId(moduleLeaderId.isEmpty() ? null : moduleLeaderId);
        }
        if (request.getBoardCoachId() != null) {
            String boardCoachId = request.getBoardCoachId().trim();
            project.setBoardCoachId(boardCoachId.isEmpty() ? null : boardCoachId);
        }
        if (request.getPmoId() != null) {
            String pmoId = request.getPmoId().trim();
            project.setPmoId(pmoId.isEmpty() ? null : pmoId);
        }
        if (request.getControllerId() != null) {
            String controllerId = request.getControllerId().trim();
            project.setControllerId(controllerId.isEmpty() ? null : controllerId);
        }

        project = projectRepository.save(project);
        return buildProjectNode(project);
    }

    private NodeDto updateInitiative(UpdateNodeRequest request) {
        Initiative initiative = initiativeRepository.findById(request.getNodeId())
                .orElseThrow(() -> new RuntimeException("Initiative not found: " + request.getNodeId()));

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            initiative.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            String desc = request.getDescription().trim();
            initiative.setDescription(desc.isEmpty() ? null : desc);
        }
        // Initiative는 String ID 필드를 사용
        if (request.getModuleLeaderId() != null) {
            String moduleLeaderId = request.getModuleLeaderId().trim();
            initiative.setModuleLeaderId(moduleLeaderId.isEmpty() ? null : moduleLeaderId);
        }
        if (request.getBoardCoachId() != null) {
            String boardCoachId = request.getBoardCoachId().trim();
            initiative.setBoardCoachId(boardCoachId.isEmpty() ? null : boardCoachId);
        }
        if (request.getPmoId() != null) {
            String pmoId = request.getPmoId().trim();
            initiative.setPmoId(pmoId.isEmpty() ? null : pmoId);
        }
        if (request.getControllerId() != null) {
            String controllerId = request.getControllerId().trim();
            initiative.setControllerId(controllerId.isEmpty() ? null : controllerId);
        }

        initiative = initiativeRepository.save(initiative);
        return buildInitiativeNode(initiative);
    }

    private NodeDto updateMeasure(UpdateNodeRequest request) {
        Measure measure = measureRepository.findById(request.getNodeId())
                .orElseThrow(() -> new RuntimeException("Measure not found: " + request.getNodeId()));

        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            measure.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            String desc = request.getDescription().trim();
            measure.setDescription(desc.isEmpty() ? null : desc);
        }
        // Measure는 String ID 필드를 사용
        if (request.getControllerId() != null) {
            String controllerId = request.getControllerId().trim();
            measure.setControllerId(controllerId.isEmpty() ? null : controllerId);
        }
        if (request.getBoardCoachId() != null) {
            String boardCoachId = request.getBoardCoachId().trim();
            measure.setBoardCoachId(boardCoachId.isEmpty() ? null : boardCoachId);
        }
        if (request.getModuleLeaderId() != null) {
            String moduleLeaderId = request.getModuleLeaderId().trim();
            measure.setModuleLeaderId(moduleLeaderId.isEmpty() ? null : moduleLeaderId);
        }
        // PMO 업데이트 추가
        if (request.getPmoId() != null) {
            String pmoId = request.getPmoId().trim();
            measure.setPmoId(pmoId.isEmpty() ? null : pmoId);
        }

        measure = measureRepository.save(measure);
        return buildMeasureNode(measure);
    }

    /**
     * 노드 삭제
     */
    public void deleteNode(Long nodeId, String nodeType) {
        switch (nodeType.toLowerCase()) {
            case "folder":
                deleteFolder(nodeId);
                break;
            case "module":
                deleteModule(nodeId);
                break;
            case "workstream":
                deleteWorkstream(nodeId);
                break;
            case "project":
                deleteProject(nodeId);
                break;
            case "initiative":
                deleteInitiative(nodeId);
                break;
            case "measure":
                deleteMeasure(nodeId);
                break;
            default:
                throw new IllegalArgumentException("Unknown node type: " + nodeType);
        }
    }

    private void deleteFolder(Long folderId) {
        // 존재 여부 및 활성화 상태 확인 (useYn = true인 폴더만 삭제 가능)
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found: " + folderId));

        if (!folder.getUseYn()) {
            log.warn("[deleteFolder] Folder already deleted: ID: {}, Name: {}", folderId, folder.getName());
            return; // 이미 삭제된 폴더는 무시
        }

        log.info("[deleteFolder] Attempting to delete folder ID: {}, Name: {}, Level: {}",
                folderId, folder.getName(), folder.getLevel());

        if (folder.getLevel() != null && folder.getLevel() == 1) {
            throw new IllegalArgumentException("Cannot delete top-level folder (level 1): " + folder.getName());
        }

        // 1. 하위 폴더들 재귀적으로 삭제
        List<Folder> childFolders = folderRepository.findByParentFolderIdAndUseYnTrue(folderId);
        log.debug("[deleteFolder] Found {} child folders to delete", childFolders.size());
        for (Folder child : childFolders) {
            deleteFolder(child.getId());
        }

        // 2. 해당 폴더의 모듈들 삭제
        List<Module> modules = moduleRepository.findByFolderIdAndUseYnTrue(folderId);
        log.debug("[deleteFolder] Found {} modules to delete", modules.size());
        for (Module mod : modules) {
            deleteModule(mod.getId());
        }

        // Soft delete 최적화: 직접 UPDATE 쿼리 사용 (SELECT 후 UPDATE 대신)
        folderRepository.softDeleteById(folderId);

        // 영속성 컨텍스트에서 해당 폴더 엔티티 제거 (캐시 무효화)
        entityManager.flush();
        entityManager.clear();

        log.info("[deleteFolder] Successfully deleted folder ID: {}, Name: {}", folderId, folder.getName());
    }

    private void deleteModule(Long moduleId) {
        // 존재 여부 확인
        if (!moduleRepository.existsById(moduleId)) {
            throw new RuntimeException("Module not found: " + moduleId);
        }

        // 워크스트림들 삭제
        List<Workstream> workstreams = workstreamRepository.findByModuleIdAndUseYnTrue(moduleId);
        for (Workstream ws : workstreams) {
            deleteWorkstream(ws.getId());
        }

        // 3. Measure들 삭제
        List<Measure> measures = measureRepository.findByModuleIdAndUseYnTrue(moduleId);
        for (Measure m : measures) {
            deleteMeasure(m.getId());
        }

        // Soft delete 최적화: 직접 UPDATE 쿼리 사용
        moduleRepository.softDeleteById(moduleId);
    }

    private void deleteWorkstream(Long workstreamId) {
        // 존재 여부 확인
        if (!workstreamRepository.existsById(workstreamId)) {
            throw new RuntimeException("Workstream not found: " + workstreamId);
        }

        // 프로젝트들 삭제
        List<Project> projects = projectRepository.findByWorkstreamIdAndUseYnTrue(workstreamId);
        for (Project p : projects) {
            deleteProject(p.getId());
        }

        // 3. Initiative들 삭제
        List<Initiative> initiatives = initiativeRepository.findByWorkstreamIdAndUseYnTrue(workstreamId);
        for (Initiative i : initiatives) {
            deleteInitiative(i.getId());
        }

        // 4. Measure들 삭제
        List<Measure> measures = measureRepository.findByWorkstreamIdAndUseYnTrue(workstreamId);
        for (Measure m : measures) {
            deleteMeasure(m.getId());
        }

        // Soft delete 최적화: 직접 UPDATE 쿼리 사용
        workstreamRepository.softDeleteById(workstreamId);
    }

    private void deleteProject(Long projectId) {
        // 존재 여부 확인
        if (!projectRepository.existsById(projectId)) {
            throw new RuntimeException("Project not found: " + projectId);
        }

        // Initiative들 삭제
        List<Initiative> initiatives = initiativeRepository.findByProjectIdAndUseYnTrue(projectId);
        for (Initiative i : initiatives) {
            deleteInitiative(i.getId());
        }

        // 3. Measure들 삭제
        List<Measure> measures = measureRepository.findByProjectIdAndUseYnTrue(projectId);
        for (Measure m : measures) {
            deleteMeasure(m.getId());
        }

        // Soft delete 최적화: 직접 UPDATE 쿼리 사용
        projectRepository.softDeleteById(projectId);
    }

    private void deleteInitiative(Long initiativeId) {
        // 존재 여부 확인
        if (!initiativeRepository.existsById(initiativeId)) {
            throw new RuntimeException("Initiative not found: " + initiativeId);
        }

        // Measure들 삭제
        List<Measure> measures = measureRepository.findByInitiativeIdAndUseYnTrue(initiativeId);
        for (Measure m : measures) {
            deleteMeasure(m.getId());
        }

        // Soft delete 최적화: 직접 UPDATE 쿼리 사용
        initiativeRepository.softDeleteById(initiativeId);
    }

    private void deleteMeasure(Long measureId) {
        // 존재 여부 확인
        if (!measureRepository.existsById(measureId)) {
            throw new RuntimeException("Measure not found: " + measureId);
        }
        // Soft delete 최적화: 직접 UPDATE 쿼리 사용
        measureRepository.softDeleteById(measureId);
    }

    // 자기 자신의 하위인지 확인하는 헬퍼 메서드들
    private boolean isDescendantFolder(Folder folder, Long folderId) {
        if (folder.getId().equals(folderId))
            return true;
        if (folder.getParentFolder() != null) {
            return isDescendantFolder(folder.getParentFolder(), folderId);
        }
        return false;
    }

    public List<String> getCreatableNodeTypes(String parentType) {
        switch (parentType.toLowerCase()) {
            case "folder":
                return List.of("folder", "module");
            case "module":
                // Module 아래에는 Workstream 또는 Measure 생성 가능
                return List.of("workstream", "measure");
            case "workstream":
                // Workstream 아래에는 Initiative 또는 Project 생성 가능
                return List.of("initiative", "project");
            case "project":
                // Project 아래에는 Initiative 또는 Measure 생성 가능
                return List.of("initiative", "measure");
            case "initiative":
                // Initiative 아래에는 Measure 생성 가능
                return List.of("measure");
            case "measure":
                return List.of(); // Measure는 최하위 노드이므로 그 아래에는 노드를 생성할 수 없음
            default:
                return List.of("folder"); // 최상위는 folder만 생성 가능
        }
    }

    /**
     * Root folder 아래의 모든 Module 목록 조회
     */
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public List<NodeDto> getRootModules() {
        // 영속성 컨텍스트 클리어하여 항상 최신 데이터 조회
        entityManager.clear();

        // Level 1 폴더들 조회 (useYn = true만)
        List<Folder> rootFolders = folderRepository.findByLevelAndUseYnTrue(1);

        // 추가 안전장치: useYn = true인 폴더만 필터링
        rootFolders = rootFolders.stream()
                .filter(f -> f.getUseYn() != null && f.getUseYn())
                .collect(Collectors.toList());

        List<NodeDto> allModules = new ArrayList<>();

        for (Folder folder : rootFolders) {
            // 각 폴더 아래의 모든 Module 조회
            List<Module> modules = moduleRepository.findByFolderIdAndUseYnTrue(folder.getId());

            for (Module module : modules) {
                NodeDto nodeDto = new NodeDto();
                nodeDto.setId(module.getId());
                nodeDto.setName(module.getName());
                nodeDto.setType("module");
                allModules.add(nodeDto);
            }
        }

        return allModules;
    }

    /**
     * 특정 Folder 아래의 Module 목록 조회 (재귀적으로 모든 하위 folder 포함)
     */
    @Transactional(readOnly = true, propagation = Propagation.REQUIRES_NEW)
    public List<NodeDto> getModulesByFolderId(Long folderId) {
        log.info("[HierarchyService] getModulesByFolderId called with folderId: {}", folderId);

        // 영속성 컨텍스트 클리어하여 항상 최신 데이터 조회
        entityManager.clear();

        // 특정 folder의 모든 하위 folder ID 조회 (자기 자신 포함)
        List<Long> allFolderIds = new ArrayList<>();
        allFolderIds.add(folderId); // 자기 자신 포함

        // 재귀적으로 모든 하위 folder 찾기 (parent-child 관계 사용, useYn = true만)
        List<Long> descendantFolderIds = findAllDescendantFolderIds(folderId);
        allFolderIds.addAll(descendantFolderIds);

        log.info("[HierarchyService] Found {} folders (including self and descendants) for folderId: {}",
                allFolderIds.size(), folderId);

        // 2. 모든 folder들 아래의 Module 조회
        Set<Long> moduleIds = new HashSet<>(); // 중복 제거를 위해 Set 사용
        List<NodeDto> moduleDtos = new ArrayList<>();

        for (Long folderIdToSearch : allFolderIds) {
            List<Module> modules = moduleRepository.findByFolderIdAndUseYnTrue(folderIdToSearch);
            log.debug("[HierarchyService] Found {} modules in folderId: {}", modules.size(), folderIdToSearch);

            for (Module module : modules) {
                // 중복 제거 (같은 Module이 여러 folder에 속할 수 있음)
                if (!moduleIds.contains(module.getId())) {
                    moduleIds.add(module.getId());
                    log.debug("[HierarchyService] Processing module: id={}, name={}, folderId={}",
                            module.getId(), module.getName(), folderIdToSearch);
                    NodeDto nodeDto = new NodeDto();
                    nodeDto.setId(module.getId());
                    nodeDto.setName(module.getName());
                    nodeDto.setType("module");
                    moduleDtos.add(nodeDto);
                }
            }
        }

        log.info("[HierarchyService] Returning {} unique module DTOs", moduleDtos.size());
        return moduleDtos;
    }

    /**
     * 특정 Module 아래의 모든 Workstream 목록 조회
     */
    public List<NodeDto> getWorkstreamsByModuleId(Long moduleId) {
        log.info("[HierarchyService] getWorkstreamsByModuleId called with moduleId: {}", moduleId);

        // 해당 모듈에 속한 모든 Workstream 조회 (모든 하위 Workstream도 module_id를 가지고 있음)
        List<Workstream> workstreams = workstreamRepository.findByModuleIdAndUseYnTrue(moduleId);

        List<NodeDto> workstreamDtos = workstreams.stream()
                .map(ws -> {
                    NodeDto dto = new NodeDto();
                    dto.setId(ws.getId());
                    dto.setName(ws.getName());
                    dto.setType("workstream");
                    return dto;
                })
                .collect(Collectors.toList());

        log.info("[HierarchyService] Found {} workstreams for moduleId: {}", workstreamDtos.size(), moduleId);
        return workstreamDtos;
    }

    /**
     * 재귀적으로 모든 하위 folder ID 찾기 (parent-child 관계 사용 -> Path 기반 최적화)
     */
    private List<Long> findAllDescendantFolderIds(Long folderId) {
        // [Performance] Path 기반 조회 사용 (재귀 호출 제거)
        // useYn = true인 폴더만 조회
        Folder folder = folderRepository.findByIdAndUseYnTrue(folderId).orElse(null);
        if (folder == null || folder.getFolderPath() == null) {
            return new ArrayList<>();
        }

        // folderPath/ 로 시작하는 모든 폴더 조회 (자기 자신 제외, useYn = true만)
        List<Folder> descendants = folderRepository.findByFolderPathStartingWith(folder.getFolderPath() + "/");
        return descendants.stream()
                .filter(f -> f.getUseYn() != null && f.getUseYn()) // 추가 안전장치
                .map(Folder::getId)
                .collect(Collectors.toList());
    }

    // ========== 배치 로딩 메서드들 (N+1 쿼리 문제 해결) ==========

    /**
     * 모든 자식 폴더를 Map으로 로드 (parentId -> List<Folder>)
     */
    private Map<Long, List<Folder>> loadAllChildFolders() {
        // N+1 문제 해결을 위해 findAllWithParent() 사용
        List<Folder> allFolders = folderRepository.findAllWithParent();
        return allFolders.stream()
                .filter(f -> f.getParentFolder() != null && f.getUseYn() != null && f.getUseYn())
                .collect(Collectors.groupingBy(f -> f.getParentFolder().getId()));
    }

    /**
     * 모든 모듈을 폴더별로 Map으로 로드 (folderId -> List<Mod>)
     */
    private Map<Long, List<Module>> loadAllModsByFolder() {
        // N+1 문제 해결을 위해 findAllWithFolder() 사용
        List<Module> allMods = moduleRepository.findAllWithFolder();
        return allMods.stream()
                .filter(m -> m.getFolder() != null)
                .collect(Collectors.groupingBy(m -> m.getFolder().getId()));
    }

    /**
     * 모든 워크스트림을 모듈별로 Map으로 로드 (modId -> List<Workstream>)
     */
    private Map<Long, List<Workstream>> loadAllWorkstreamsByMod() {
        // N+1 문제 해결을 위해 findAllWithModule() 사용
        List<Workstream> allWorkstreams = workstreamRepository.findAllWithModule();
        return allWorkstreams.stream()
                .filter(w -> w.getModule() != null)
                .collect(Collectors.groupingBy(w -> w.getModule().getId()));
    }

    /**
     * 모든 프로젝트를 워크스트림별로 Map으로 로드 (workstreamId -> List<Project>)
     */
    private Map<Long, List<Project>> loadAllProjectsByWorkstream() {
        // N+1 문제 해결을 위해 findAllWithWorkstream() 사용
        List<Project> allProjects = projectRepository.findAllWithWorkstream();
        return allProjects.stream()
                .filter(p -> p.getWorkstream() != null)
                .collect(Collectors.groupingBy(p -> p.getWorkstream().getId()));
    }

    /**
     * 모든 Initiative를 워크스트림별로 Map으로 로드 (workstreamId -> List<Initiative>)
     */
    private Map<Long, List<Initiative>> loadAllInitiativesByWorkstream() {
        // N+1 문제 해결을 위해 findAllWithParents() 사용
        List<Initiative> allInitiatives = initiativeRepository.findAllWithParents();
        return allInitiatives.stream()
                .filter(i -> i.getWorkstream() != null && i.getProject() == null)
                .collect(Collectors.groupingBy(i -> i.getWorkstream().getId()));
    }

    /**
     * 모든 Initiative를 프로젝트별로 Map으로 로드 (projectId -> List<Initiative>)
     */
    private Map<Long, List<Initiative>> loadAllInitiativesByProject() {
        // N+1 문제 해결을 위해 findAllWithParents() 사용
        List<Initiative> allInitiatives = initiativeRepository.findAllWithParents();
        return allInitiatives.stream()
                .filter(i -> i.getProject() != null)
                .collect(Collectors.groupingBy(i -> i.getProject().getId()));
    }

    /**
     * 모든 Measure를 상위 계층 정보와 함께 로드 (배치 로딩 최적화)
     */
    private List<Measure> loadAllMeasuresWithHierarchy() {
        return measureRepository.findAllWithHierarchy();
    }

    /**
     * 모든 Measure를 모듈별로 Map으로 로드 (modId -> List<Measure>)
     */
    private Map<Long, List<Measure>> loadAllMeasuresByMod() {
        List<Measure> allMeasures = loadAllMeasuresWithHierarchy();
        return allMeasures.stream()
                .filter(m -> m.getModule() != null && m.getWorkstream() == null && m.getProject() == null
                        && m.getInitiative() == null)
                .collect(Collectors.groupingBy(m -> m.getModule().getId()));
    }

    /**
     * 모든 Measure를 워크스트림별로 Map으로 로드 (workstreamId -> List<Measure>)
     */
    private Map<Long, List<Measure>> loadAllMeasuresByWorkstream() {
        List<Measure> allMeasures = loadAllMeasuresWithHierarchy();
        return allMeasures.stream()
                .filter(m -> m.getWorkstream() != null && m.getProject() == null && m.getInitiative() == null)
                .collect(Collectors.groupingBy(m -> m.getWorkstream().getId()));
    }

    /**
     * 모든 Measure를 프로젝트별로 Map으로 로드 (projectId -> List<Measure>)
     */
    private Map<Long, List<Measure>> loadAllMeasuresByProject() {
        List<Measure> allMeasures = loadAllMeasuresWithHierarchy();
        return allMeasures.stream()
                .filter(m -> m.getProject() != null && m.getInitiative() == null)
                .collect(Collectors.groupingBy(m -> m.getProject().getId()));
    }

    /**
     * 모든 Measure를 Initiative별로 Map으로 로드 (initiativeId -> List<Measure>)
     */
    private Map<Long, List<Measure>> loadAllMeasuresByInitiative() {
        List<Measure> allMeasures = loadAllMeasuresWithHierarchy();
        return allMeasures.stream()
                .filter(m -> m.getInitiative() != null)
                .collect(Collectors.groupingBy(m -> m.getInitiative().getId()));
    }

    /**
     * 배치 로드된 데이터를 사용하여 Folder 노드 빌드 (최적화 버전)
     */
    private NodeDto buildFolderNodeOptimized(
            Folder folder,
            Map<Long, List<Folder>> childFoldersMap,
            Map<Long, List<Module>> modsByFolderMap,
            Map<Long, List<Workstream>> workstreamsByModMap,
            Map<Long, List<Project>> projectsByWorkstreamMap,
            Map<Long, List<Initiative>> initiativesByWorkstreamMap,
            Map<Long, List<Initiative>> initiativesByProjectMap,
            Map<Long, List<Measure>> measuresByModMap,
            Map<Long, List<Measure>> measuresByWorkstreamMap,
            Map<Long, List<Measure>> measuresByProjectMap,
            Map<Long, List<Measure>> measuresByInitiativeMap) {
        // useYn = false인 폴더는 빌드하지 않음
        if (folder.getUseYn() == null || !folder.getUseYn()) {
            return null;
        }

        NodeDto node = new NodeDto(
                folder.getId(),
                folder.getName(),
                "folder",
                folder.getLevel());

        node.setFolderPath(folder.getFolderPath());

        // 하위 폴더들 (useYn = true만 필터링)
        List<Folder> childFolders = childFoldersMap.getOrDefault(folder.getId(), Collections.emptyList())
                .stream()
                .filter(f -> f.getUseYn() != null && f.getUseYn())
                .collect(Collectors.toList());
        if (!childFolders.isEmpty()) {
            List<NodeDto> childFolderNodes = childFolders.stream()
                    .map(childFolder -> buildFolderNodeOptimized(
                            childFolder,
                            childFoldersMap,
                            modsByFolderMap,
                            workstreamsByModMap,
                            projectsByWorkstreamMap,
                            initiativesByWorkstreamMap,
                            initiativesByProjectMap,
                            measuresByModMap,
                            measuresByWorkstreamMap,
                            measuresByProjectMap,
                            measuresByInitiativeMap))
                    .filter(childNode -> childNode != null) // null인 경우 필터링 (이미 삭제된 폴더)
                    .collect(Collectors.toList());
            node.getChildren().addAll(childFolderNodes);
        }

        // 모듈들
        List<Module> mods = modsByFolderMap.getOrDefault(folder.getId(), Collections.emptyList());

        if (!mods.isEmpty()) {
            List<NodeDto> modNodes = mods.stream()
                    .map(mod -> buildModNodeOptimized(
                            mod,
                            workstreamsByModMap,
                            projectsByWorkstreamMap,
                            initiativesByWorkstreamMap,
                            initiativesByProjectMap,
                            measuresByModMap,
                            measuresByWorkstreamMap,
                            measuresByProjectMap,
                            measuresByInitiativeMap))
                    .collect(Collectors.toList());
            node.getChildren().addAll(modNodes);
        }

        return node;
    }

    /**
     * 배치 로드된 데이터를 사용하여 Mod 노드 빌드 (최적화 버전)
     */
    private NodeDto buildModNodeOptimized(
            Module mod,
            Map<Long, List<Workstream>> workstreamsByModMap,
            Map<Long, List<Project>> projectsByWorkstreamMap,
            Map<Long, List<Initiative>> initiativesByWorkstreamMap,
            Map<Long, List<Initiative>> initiativesByProjectMap,
            Map<Long, List<Measure>> measuresByModMap,
            Map<Long, List<Measure>> measuresByWorkstreamMap,
            Map<Long, List<Measure>> measuresByProjectMap,
            Map<Long, List<Measure>> measuresByInitiativeMap) {
        NodeDto node = new NodeDto(
                mod.getId(),
                mod.getName(),
                "module",
                2);

        // 워크스트림들
        List<Workstream> workstreams = workstreamsByModMap.getOrDefault(mod.getId(), Collections.emptyList());

        if (!workstreams.isEmpty()) {
            List<NodeDto> workstreamNodes = workstreams.stream()
                    .map(ws -> buildWorkstreamNodeOptimized(
                            ws,
                            projectsByWorkstreamMap,
                            initiativesByWorkstreamMap,
                            initiativesByProjectMap,
                            measuresByWorkstreamMap,
                            measuresByProjectMap,
                            measuresByInitiativeMap))
                    .collect(Collectors.toList());
            node.getChildren().addAll(workstreamNodes);
        }

        // Measure들
        List<Measure> measures = measuresByModMap.getOrDefault(mod.getId(), Collections.emptyList());
        if (!measures.isEmpty()) {
            List<NodeDto> measureNodes = measures.stream()
                    .map(this::buildMeasureNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(measureNodes);
        }

        return node;
    }

    /**
     * 배치 로드된 데이터를 사용하여 Workstream 노드 빌드 (최적화 버전)
     */
    private NodeDto buildWorkstreamNodeOptimized(
            Workstream workstream,
            Map<Long, List<Project>> projectsByWorkstreamMap,
            Map<Long, List<Initiative>> initiativesByWorkstreamMap,
            Map<Long, List<Initiative>> initiativesByProjectMap,
            Map<Long, List<Measure>> measuresByWorkstreamMap,
            Map<Long, List<Measure>> measuresByProjectMap,
            Map<Long, List<Measure>> measuresByInitiativeMap) {
        NodeDto node = new NodeDto(
                workstream.getId(),
                workstream.getName(),
                "workstream",
                3);

        // 프로젝트들
        List<Project> projects = projectsByWorkstreamMap.getOrDefault(workstream.getId(), Collections.emptyList());

        if (!projects.isEmpty()) {
            List<NodeDto> projectNodes = projects.stream()
                    .map(project -> buildProjectNodeOptimized(
                            project,
                            initiativesByProjectMap,
                            measuresByProjectMap,
                            measuresByInitiativeMap))
                    .collect(Collectors.toList());
            node.getChildren().addAll(projectNodes);
        }

        // Initiative들 (워크스트림에 직접 연결된)
        List<Initiative> initiatives = initiativesByWorkstreamMap.getOrDefault(workstream.getId(),
                Collections.emptyList());

        if (!initiatives.isEmpty()) {
            List<NodeDto> initiativeNodes = initiatives.stream()
                    .map(initiative -> buildInitiativeNodeOptimized(
                            initiative,
                            measuresByInitiativeMap))
                    .collect(Collectors.toList());
            node.getChildren().addAll(initiativeNodes);
        }

        // Measure들
        List<Measure> measures = measuresByWorkstreamMap.getOrDefault(workstream.getId(), Collections.emptyList());
        if (!measures.isEmpty()) {
            List<NodeDto> measureNodes = measures.stream()
                    .map(this::buildMeasureNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(measureNodes);
        }

        return node;
    }

    /**
     * 배치 로드된 데이터를 사용하여 Project 노드 빌드 (최적화 버전)
     */
    private NodeDto buildProjectNodeOptimized(
            Project project,
            Map<Long, List<Initiative>> initiativesByProjectMap,
            Map<Long, List<Measure>> measuresByProjectMap,
            Map<Long, List<Measure>> measuresByInitiativeMap) {
        NodeDto node = new NodeDto(
                project.getId(),
                project.getName(),
                "project",
                4);

        // Initiative들 (프로젝트에 직접 연결된)
        List<Initiative> initiatives = initiativesByProjectMap.getOrDefault(project.getId(), Collections.emptyList());

        if (!initiatives.isEmpty()) {
            List<NodeDto> initiativeNodes = initiatives.stream()
                    .map(initiative -> buildInitiativeNodeOptimized(
                            initiative,
                            measuresByInitiativeMap))
                    .collect(Collectors.toList());
            node.getChildren().addAll(initiativeNodes);
        }

        // Measure들
        List<Measure> measures = measuresByProjectMap.getOrDefault(project.getId(), Collections.emptyList());
        if (!measures.isEmpty()) {
            List<NodeDto> measureNodes = measures.stream()
                    .map(this::buildMeasureNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(measureNodes);
        }

        return node;
    }

    /**
     * 배치 로드된 데이터를 사용하여 Initiative 노드 빌드 (최적화 버전)
     */
    private NodeDto buildInitiativeNodeOptimized(
            Initiative initiative,
            Map<Long, List<Measure>> measuresByInitiativeMap) {
        NodeDto node = new NodeDto(
                initiative.getId(),
                initiative.getName(),
                "initiative",
                4);

        // Measure들
        List<Measure> measures = measuresByInitiativeMap.getOrDefault(initiative.getId(), Collections.emptyList());
        if (!measures.isEmpty()) {
            List<NodeDto> measureNodes = measures.stream()
                    .map(this::buildMeasureNode)
                    .collect(Collectors.toList());
            node.getChildren().addAll(measureNodes);
        }

        return node;
    }

    /**
     * Module 상세 정보 조회
     */
    public ModuleDetailDto getModuleDetail(Long moduleId) {
        Module module = moduleRepository.findByIdWithModuleLeader(moduleId)
                .orElseThrow(() -> new RuntimeException("Module not found: " + moduleId));

        // use_yn = false인 Module은 조회하지 않음
        if (module.getUseYn() == null || !module.getUseYn()) {
            throw new RuntimeException("Module is not active (use_yn = false): " + moduleId);
        }

        ModuleDetailDto dto = new ModuleDetailDto();

        // 기본 정보
        dto.setId(module.getId());
        dto.setName(module.getName());
        dto.setDescription(module.getDescription());

        // 부모 노드 정보
        if (module.getFolder() != null) {
            dto.setFolderId(module.getFolder().getId());
            dto.setFolderName(module.getFolder().getName());
        }

        // Module Leader 정보
        if (module.getModuleLeader() != null) {
            dto.setModuleLeaderId(module.getModuleLeader().getId());
            dto.setModuleLeaderName(module.getModuleLeader().getName());
        }

        // Creator 정보
        if (module.getCreator() != null) {
            dto.setCreatorId(module.getCreator().getId());
            dto.setCreatorName(module.getCreator().getName());
        }

        dto.setRegisteredDate(module.getRegisteredDate());
        dto.setModifiedDate(module.getModifiedDate());

        return dto;
    }

    /**
     * 노드 상세 정보 조회 (승인권자 정보 포함)
     */
    public NodeDetailDto getNodeDetail(Long nodeId, String nodeType) {
        switch (nodeType.toLowerCase()) {
            case "folder":
                return getFolderDetail(nodeId);
            case "module":
                return getModuleDetailForNode(nodeId);
            case "workstream":
                return getWorkstreamDetail(nodeId);
            case "project":
                return getProjectDetail(nodeId);
            case "initiative":
                return getInitiativeDetail(nodeId);
            case "measure":
                return getMeasureDetail(nodeId);
            default:
                throw new IllegalArgumentException("Unknown node type: " + nodeType);
        }
    }

    private NodeDetailDto getFolderDetail(Long folderId) {
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found: " + folderId));

        NodeDetailDto dto = new NodeDetailDto();
        dto.setId(folder.getId());
        dto.setName(folder.getName());
        dto.setDescription(folder.getDescription());
        dto.setNodeType("folder");
        // 승인자 정보 (String 필드)
        dto.setModuleLeaderId(folder.getModuleLeaderId());
        dto.setBoardCoachId(folder.getBoardCoachId());
        dto.setControllerId(folder.getControllerId());
        // pmo_id는 승인자용 (folder_pmo_id와 별개, 승인자용 pmoId 우선)
        if (folder.getPmoId() != null) {
            dto.setPmoId(folder.getPmoId());
        } else if (folder.getFolderPmo() != null) {
            // folderPmo는 최상위 폴더용 (User 엔티티), 승인자용 pmoId가 없을 때만 사용
            dto.setPmoId(folder.getFolderPmo().getId());
        }
        dto.setRegisteredDate(folder.getRegisteredDate());
        dto.setModifiedDate(folder.getModifiedDate());
        return dto;
    }

    private NodeDetailDto getModuleDetailForNode(Long moduleId) {
        Module module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("Module not found: " + moduleId));

        NodeDetailDto dto = new NodeDetailDto();
        dto.setId(module.getId());
        dto.setName(module.getName());
        dto.setDescription(module.getDescription());
        dto.setNodeType("module");
        dto.setModuleLeaderId(module.getModuleLeaderId());
        dto.setBoardCoachId(module.getBoardCoachId());
        dto.setPmoId(module.getPmoId());
        dto.setControllerId(module.getControllerId());
        dto.setRegisteredDate(module.getRegisteredDate());
        dto.setModifiedDate(module.getModifiedDate());
        return dto;
    }

    private NodeDetailDto getWorkstreamDetail(Long workstreamId) {
        Workstream workstream = workstreamRepository.findById(workstreamId)
                .orElseThrow(() -> new RuntimeException("Workstream not found: " + workstreamId));

        NodeDetailDto dto = new NodeDetailDto();
        dto.setId(workstream.getId());
        dto.setName(workstream.getName());
        dto.setDescription(workstream.getDescription());
        dto.setNodeType("workstream");
        // 승인자 정보
        dto.setModuleLeaderId(workstream.getModuleLeaderId());
        dto.setBoardCoachId(workstream.getBoardCoachId());
        dto.setPmoId(workstream.getPmoId());
        dto.setControllerId(workstream.getControllerId());
        dto.setRegisteredDate(workstream.getRegisteredDate());
        dto.setModifiedDate(workstream.getModifiedDate());
        return dto;
    }

    private NodeDetailDto getProjectDetail(Long projectId) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found: " + projectId));

        NodeDetailDto dto = new NodeDetailDto();
        dto.setId(project.getId());
        dto.setName(project.getName());
        dto.setDescription(project.getDescription());
        dto.setNodeType("project");
        // 승인자 정보
        dto.setModuleLeaderId(project.getModuleLeaderId());
        dto.setBoardCoachId(project.getBoardCoachId());
        dto.setPmoId(project.getPmoId());
        dto.setControllerId(project.getControllerId());
        dto.setRegisteredDate(project.getRegisteredDate());
        dto.setModifiedDate(project.getModifiedDate());
        return dto;
    }

    private NodeDetailDto getInitiativeDetail(Long initiativeId) {
        Initiative initiative = initiativeRepository.findById(initiativeId)
                .orElseThrow(() -> new RuntimeException("Initiative not found: " + initiativeId));

        NodeDetailDto dto = new NodeDetailDto();
        dto.setId(initiative.getId());
        dto.setName(initiative.getName());
        dto.setDescription(initiative.getDescription());
        dto.setNodeType("initiative");
        dto.setModuleLeaderId(initiative.getModuleLeaderId());
        dto.setBoardCoachId(initiative.getBoardCoachId());
        dto.setPmoId(initiative.getPmoId());
        dto.setControllerId(initiative.getControllerId());
        dto.setRegisteredDate(initiative.getRegisteredDate());
        dto.setModifiedDate(initiative.getModifiedDate());
        return dto;
    }

    private NodeDetailDto getMeasureDetail(Long measureId) {
        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        NodeDetailDto dto = new NodeDetailDto();
        dto.setId(measure.getId());
        dto.setName(measure.getName());
        dto.setDescription(measure.getDescription());
        dto.setNodeType("measure");
        // 승인자 정보
        dto.setModuleLeaderId(measure.getModuleLeaderId());
        dto.setBoardCoachId(measure.getBoardCoachId());
        dto.setPmoId(measure.getPmoId());
        dto.setControllerId(measure.getControllerId());
        dto.setRegisteredDate(measure.getRegisteredDate());
        dto.setModifiedDate(measure.getModifiedDate());
        return dto;
    }

    /**
     * 노드의 전체 경로 조회 (상위 노드부터 현재 노드까지)
     * 
     * @param nodeId   노드 ID
     * @param nodeType 노드 타입 (folder, module, workstream, project, initiative,
     *                 measure)
     * @return 경로 리스트 (상위 노드부터 현재 노드까지)
     */
    public List<String> getNodePath(Long nodeId, String nodeType) {
        List<String> path = new ArrayList<>();

        switch (nodeType.toLowerCase()) {
            case "folder":
                buildFolderPath(nodeId, path);
                break;
            case "module":
                buildModulePath(nodeId, path);
                break;
            case "workstream":
                buildWorkstreamPath(nodeId, path);
                break;
            case "project":
                buildProjectPath(nodeId, path);
                break;
            case "initiative":
                buildInitiativePath(nodeId, path);
                break;
            case "measure":
                buildMeasurePath(nodeId, path);
                break;
            default:
                throw new RuntimeException("Unknown node type: " + nodeType);
        }

        return path;
    }

    private void buildFolderPath(Long folderId, List<String> path) {
        Folder folder = folderRepository.findById(folderId)
                .orElseThrow(() -> new RuntimeException("Folder not found: " + folderId));

        if (folder.getParentFolder() != null) {
            buildFolderPath(folder.getParentFolder().getId(), path);
        }
        path.add(folder.getName());
    }

    private void buildModulePath(Long moduleId, List<String> path) {
        Module module = moduleRepository.findById(moduleId)
                .orElseThrow(() -> new RuntimeException("Module not found: " + moduleId));

        if (module.getFolder() != null) {
            buildFolderPath(module.getFolder().getId(), path);
        }
        path.add(module.getName());
    }

    private void buildWorkstreamPath(Long workstreamId, List<String> path) {
        Workstream workstream = workstreamRepository.findById(workstreamId)
                .orElseThrow(() -> new RuntimeException("Workstream not found: " + workstreamId));

        if (workstream.getModule() != null) {
            buildModulePath(workstream.getModule().getId(), path);
        }
        path.add(workstream.getName());
    }

    private void buildProjectPath(Long projectId, List<String> path) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new RuntimeException("Project not found: " + projectId));

        if (project.getWorkstream() != null) {
            buildWorkstreamPath(project.getWorkstream().getId(), path);
        }
        path.add(project.getName());
    }

    private void buildInitiativePath(Long initiativeId, List<String> path) {
        Initiative initiative = initiativeRepository.findById(initiativeId)
                .orElseThrow(() -> new RuntimeException("Initiative not found: " + initiativeId));

        if (initiative.getProject() != null) {
            buildProjectPath(initiative.getProject().getId(), path);
        } else if (initiative.getWorkstream() != null) {
            buildWorkstreamPath(initiative.getWorkstream().getId(), path);
        }
        path.add(initiative.getName());
    }

    private void buildMeasurePath(Long measureId, List<String> path) {
        Measure measure = measureRepository.findById(measureId)
                .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

        if (measure.getInitiative() != null) {
            buildInitiativePath(measure.getInitiative().getId(), path);
        } else if (measure.getProject() != null) {
            buildProjectPath(measure.getProject().getId(), path);
        } else if (measure.getWorkstream() != null) {
            buildWorkstreamPath(measure.getWorkstream().getId(), path);
        } else if (measure.getModule() != null) {
            buildModulePath(measure.getModule().getId(), path);
        }
        path.add(measure.getName());
    }

    /**
     * 특정 Workstream 하위의 Project 목록 조회 (Dropdown용 Simple List)
     */
    public List<NodeDto> getProjectsByWorkstreamId(Long workstreamId) {
        List<Project> projects = projectRepository.findByWorkstreamIdAndUseYnTrue(workstreamId);
        return projects.stream()
                .map(p -> new NodeDto(p.getId(), p.getName(), "project", 4))
                .collect(Collectors.toList());
    }

    /**
     * 특정 Project 하위의 Initiative 목록 조회 (Dropdown용 Simple List)
     */
    public List<NodeDto> getInitiativesByProjectId(Long projectId) {
        List<Initiative> initiatives = initiativeRepository.findByProjectIdAndUseYnTrue(projectId);
        return initiatives.stream()
                .map(i -> new NodeDto(i.getId(), i.getName(), "initiative", 5))
                .collect(Collectors.toList());
    }

    /**
     * 특정 Workstream 하위의 Initiative 목록 조회 (project_id가 null인 것만)
     */
    public List<NodeDto> getInitiativesByWorkstreamId(Long workstreamId) {
        List<Initiative> initiatives = initiativeRepository.findByWorkstreamIdAndUseYnTrue(workstreamId);
        return initiatives.stream()
                .filter(i -> i.getProject() == null) // project_id가 null인 것만
                .map(i -> new NodeDto(i.getId(), i.getName(), "initiative", 5))
                .collect(Collectors.toList());
    }
}
