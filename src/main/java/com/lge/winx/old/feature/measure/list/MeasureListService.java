package com.lge.winx.old.feature.measure.list;

import com.lge.winx.old.domain.measure.Measure;
import com.lge.winx.old.domain.measure.GateRequest;
import com.lge.winx.old.domain.hierarchy.Folder;

import com.lge.winx.old.domain.user.User;

import com.lge.winx.old.feature.measure.common.dto.MeasureDetailDto;
import com.lge.winx.old.feature.measure.common.dto.MeasureTypeDto;

import com.lge.winx.old.feature.measure.list.dto.MeasureListDto;

import com.lge.winx.old.feature.measure.common.repository.MeasureRepository;
import com.lge.winx.old.feature.folder.repository.FolderRepository;
import com.lge.winx.old.feature.node.repository.WorkstreamRepository;
import com.lge.winx.old.feature.node.repository.ProjectRepository;
import com.lge.winx.old.feature.node.repository.InitiativeRepository;

import com.lge.winx.old.feature.measure.process.repository.GateRequestRepository;

import com.lge.winx.old.feature.commoncode.repository.CommonMeasureCategoryRepository;

import com.lge.winx.old.feature.user.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;

import java.util.List;

import java.util.stream.Collectors;

@Slf4j
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class MeasureListService {
    
    private final MeasureRepository measureRepository;

    private final UserRepository userRepository;

    private final CommonMeasureCategoryRepository commonMeasureCategoryRepository;

    private final GateRequestRepository gateRequestRepository;

    private final FolderRepository folderRepository;

    private final WorkstreamRepository workstreamRepository;

    private final ProjectRepository projectRepository;

    private final InitiativeRepository initiativeRepository;

    /**
     * Measure 상세 정보 조회
     */
    public MeasureDetailDto getMeasureDetail(Long measureId) {
        log.info("[getMeasureDetail] Starting to load Measure detail for ID: {}", measureId);

        Measure measure;
        try {
            // JOIN FETCH를 사용하여 Mod와 Mod의 moduleLeader를 함께 로드
            measure = measureRepository.findByIdWithModuleLeader(measureId)
                    .orElseThrow(() -> new RuntimeException("Measure not found: " + measureId));

            // use_yn = false인 Measure는 조회하지 않음
            if (measure.getUseYn() == null || !measure.getUseYn()) {
                throw new RuntimeException("Measure is not active (use_yn = false): " + measureId);
            }
        } catch (Exception e) {
            log.error("[getMeasureDetail] Error loading Measure entity for ID: {}", measureId, e);
            e.printStackTrace();
            throw new RuntimeException("Failed to load Measure: " + e.getMessage(), e);
        }

        log.info("[getMeasureDetail] Measure loaded: {}", measure.getId());
        log.info("[getMeasureDetail] Measure.module is null: {}", measure.getModule() == null);
        if (measure.getModule() != null) {
            log.info("[getMeasureDetail] Measure.module.id: {}, Measure.module.name: {}",
                    measure.getModule().getId(), measure.getModule().getName());
            log.info("[getMeasureDetail] Measure.module.moduleLeader is null: {}",
                    measure.getModule().getModuleLeader() == null);
            if (measure.getModule().getModuleLeader() != null) {
                log.info("[getMeasureDetail] Measure.module.moduleLeader.id: {}, name: {}",
                        measure.getModule().getModuleLeader().getId(),
                        measure.getModule().getModuleLeader().getName());
            }
        }

        MeasureDetailDto dto = new MeasureDetailDto();

        // 기본 정보
        dto.setId(measure.getId());
        dto.setMeasureId(measure.getMeasureId());
        dto.setName(measure.getName());
        dto.setDescription(measure.getDescription());

        dto.setHierarchyPath(measure.getHierarchyPath());
        dto.setFolderDepth(measure.getFolderDepth());

        // Creator 정보
        if (measure.getCreator() != null) {
            dto.setCreatorId(measure.getCreator().getId());
            dto.setCreatorName(measure.getCreator().getName());
        }

        // Gate Level 정보
        if (measure.getGateLevel() != null) {
            Integer gateLevelCode = measure.getGateLevel().getStatusCode();
            if (gateLevelCode != null) {
                dto.setGateLevel(gateLevelCode);
                dto.setLevelupActionName(measure.getGateLevel().getLevelupActionName());

                // [Modified] Check for pending approval request to display target step in UI
                // Gate Level을 승인중인 다음 단계로 변경하지 말고, 실제로 승인이 완료되기 전까지는 현 단계를 유지하도록 변경
                // 즉, 승인이 완료되기 전에는 measure.getGateLevel()을 DTO에 그대로 사용
                try {
                    List<GateRequest> pendingRequests = gateRequestRepository
                            .findByMeasureIdOrderByRegisteredDateDesc(measureId);

                    for (GateRequest req : pendingRequests) {
                        if (req.getRequestStatus() != null &&
                                (req.getRequestStatus().getStatusCode() == 0
                                        || req.getRequestStatus().getStatusCode() == 1)
                                && // SUBMITTED or IN_PROGRESS
                                req.getFromGateCode() != null &&
                                req.getFromGateCode().equals(gateLevelCode)) {

                            // 승인(완료) 전에는 GateLevel(단계)을 다음 단계로 변경하지 않음. 현 단계 그대로 유지

                            log.info(
                                    "[getMeasureDetail] Pending request detected ({}->{}), but maintaining current GateLevel: {}",
                                    req.getFromGateCode(), req.getToGateCode(), gateLevelCode);
                            break;
                        }
                    }
                    // 아무것도 하지 않음: gateLevel과 gateLevelName은 measure 기준 유지
                } catch (Exception e) {
                    log.warn("[getMeasureDetail] Failed to check pending requests for override", e);
                }
            } else {
                log.warn("[getMeasureDetail] Measure {} has gateLevel but getStatusCode() returned null", measureId);
            }
        }

        // 부모 노드 정보 (Traverse Up)
        com.lge.winx.old.domain.hierarchy.Module module = null;
        com.lge.winx.old.domain.hierarchy.Workstream workstream = null;
        com.lge.winx.old.domain.hierarchy.Project project = null;
        com.lge.winx.old.domain.hierarchy.Initiative initiative = null;

        try {
            if (measure.getInitiative() != null) {
                initiative = measure.getInitiative();
                if (initiative.getProject() != null) {
                    project = initiative.getProject();
                    if (project.getWorkstream() != null) {
                        workstream = project.getWorkstream();
                        if (workstream.getModule() != null) {
                            module = workstream.getModule();
                        }
                    }
                } else if (initiative.getWorkstream() != null) {
                    workstream = initiative.getWorkstream();
                    if (workstream.getModule() != null) {
                        module = workstream.getModule();
                    }
                }
            } else if (measure.getProject() != null) {
                project = measure.getProject();
                if (project.getWorkstream() != null) {
                    workstream = project.getWorkstream();
                    if (workstream.getModule() != null) {
                        module = workstream.getModule();
                    }
                }
            } else if (measure.getWorkstream() != null) {
                workstream = measure.getWorkstream();
                if (workstream.getModule() != null) {
                    module = workstream.getModule();
                }
            } else if (measure.getModule() != null) {
                module = measure.getModule();
            }
        } catch (

        Exception e) {
            log.error("[getMeasureDetail] Error traversing parent nodes for Measure ID: {}", measureId, e);
        }

        if (module != null) {
            dto.setModuleId(module.getId());
            dto.setModuleName(module.getName());

            // Module의 Folder 정보 설정
            try {
                if (module.getFolder() != null) {
                    com.lge.winx.old.domain.hierarchy.Folder currentFolder = module.getFolder();
                    dto.setFolderId(currentFolder.getId());
                    dto.setFolderName(currentFolder.getName());

                    // [Performance] Root Folder 바로 조회 (DB 컬럼 사용)
                    if (measure.getRootFolder() != null) {
                        dto.setRootFolderId(measure.getRootFolder().getId());
                        log.info("[getMeasureDetail] Root folder found (optimized): id={}, name={}",
                                measure.getRootFolder().getId(), measure.getRootFolder().getName());
                    } else {
                        // Fallback: 직접 탐색 (데이터 마이그레이션이 안된 경우를 대비)
                        log.warn("[getMeasureDetail] root_folder_id is NULL. Using fallback traversal.");
                        try {
                            com.lge.winx.old.domain.hierarchy.Folder rootFolder = currentFolder;
                            while (rootFolder != null && rootFolder.getParentFolder() != null) {
                                rootFolder = rootFolder.getParentFolder();
                            }
                            if (rootFolder != null) {
                                dto.setRootFolderId(rootFolder.getId());
                                log.info("[getMeasureDetail] Root folder found (fallback): id={}, name={}",
                                        rootFolder.getId(), rootFolder.getName());
                            }
                        } catch (Exception e) {
                            log.warn("[getMeasureDetail] Error finding root folder (fallback) for Measure ID: {}",
                                    measureId, e);
                        }
                    }
                } else {
                    log.warn("[getMeasureDetail] Module {} has no folder for Measure ID: {}",
                            module.getId(), measureId);
                }
            } catch (Exception e) {
                log.error("[getMeasureDetail] Error accessing module folder for Measure ID: {}", measureId, e);
            }
        } else {
            log.warn("[getMeasureDetail] No module found for Measure ID: {}", measureId);
        }

        if (workstream != null) {
            dto.setWorkstreamId(workstream.getId());
            dto.setWorkstreamName(workstream.getName());
        }
        if (project != null) {
            dto.setProjectId(project.getId());
            dto.setProjectName(project.getName());
        }
        if (initiative != null) {
            dto.setInitiativeId(initiative.getId());
            dto.setInitiativeName(initiative.getName());
        }

        // Measure 상세 정보
        if (measure.getMeasureType() != null) {
            dto.setMeasureTypeId(measure.getMeasureType().getId());
            dto.setMeasureTypeName(measure.getMeasureType().getCategoryName());
        }
        dto.setImplementationRisk(measure.getImplementationRisk());
        dto.setModuleLeader(measure.getModuleLeaderId());

        if (measure.getLegalEntity() != null) {
            dto.setLegalEntityId(measure.getLegalEntity().getId());
            dto.setLegalEntityName(measure.getLegalEntity().getLegalEntityName());
        }
        if (measure.getCostCenter() != null) {
            dto.setCostCenterId(measure.getCostCenter().getId());
            dto.setCostCenterName(measure.getCostCenter().getCostCenterName());
        }
        if (measure.getOhAccount() != null) {
            dto.setOhAccountId(measure.getOhAccount().getId());
            dto.setOhAccountName(measure.getOhAccount().getOhAccountName());
        }
        dto.setMeasureOwner(measure.getMeasureOwner());
        dto.setBoardCoach(measure.getBoardCoachId());
        dto.setPmo(measure.getPmoId());
        dto.setController(measure.getControllerId());

        // Module Leader 설정: Measure의 module_leader 컬럼 값을 우선 사용, 없으면 Mod의 moduleLeader
        // 사용
        String moduleLeaderId = measure
                .getModuleLeaderId();
        log.info(
                "[getMeasureDetail] Measure ID: {}, Module: {}, Measure.moduleLeaderId: {}, Module.moduleLeader: {}",
                measureId,
                measure.getModule() != null ? measure.getModule().getId() + "(" + measure.getModule().getName() + ")"
                        : "null",
                moduleLeaderId != null ? moduleLeaderId : "null",
                (measure.getModule() != null && measure.getModule().getModuleLeader() != null)
                        ? measure.getModule().getModuleLeader().getId() + "("
                                + measure.getModule().getModuleLeader().getName() + ")"
                        : "null");

        // Measure의 module_leader 컬럼에 값이 있으면 그것을 사용, 없으면 Module의 moduleLeader 사용
        if (moduleLeaderId != null && !moduleLeaderId.trim().isEmpty()) {
            // Measure에 명시적으로 설정된 moduleLeader 사용
            User moduleLeader = userRepository.findByIdWithPermission(moduleLeaderId).orElse(null);
            if (moduleLeader != null) {
                dto.setModuleLeaderId(moduleLeader.getId());
                dto.setModuleLeaderName(moduleLeader.getName());
                log.info("[getMeasureDetail] Using Measure's moduleLeader: {} ({})",
                        moduleLeader.getId(), moduleLeader.getName());
            } else {
                dto.setModuleLeaderId(moduleLeaderId);
                dto.setModuleLeaderName(null);
                log.warn("[getMeasureDetail] Module Leader ID {} not found in users table", moduleLeaderId);
            }
        } else if (measure.getModule() != null && measure.getModule().getModuleLeader() != null) {
            // Module의 moduleLeader 사용
            dto.setModuleLeaderId(measure.getModule().getModuleLeader().getId());
            dto.setModuleLeaderName(measure.getModule().getModuleLeader().getName());
            log.info("[getMeasureDetail] Using Module's moduleLeader: {} ({})",
                    measure.getModule().getModuleLeader().getId(), measure.getModule().getModuleLeader().getName());
        } else {
            log.info("[getMeasureDetail] No moduleLeader found for Measure {}", measureId);
        }

        log.info("[getMeasureDetail] Final DTO moduleLeaderId: {}, moduleLeaderName: {}", dto.getModuleLeaderId(),
                dto.getModuleLeaderName());

        dto.setIncrementalMeasure(measure.getIncrementalMeasure());

        if (measure.getFrequency() != null) {
            dto.setFrequency(measure.getFrequency());
        }
        dto.setIncludedInFinancialPlanning(measure.getIncludedInFinancialPlanning());
        dto.setDocumentationOfAssumptions(measure.getDocumentationOfAssumptions());

        dto.setRegisteredDate(measure.getRegisteredDate());
        dto.setModifiedDate(measure.getModifiedDate());

        return dto;
    }

    /**
     * 사용 가능한 모든 Measure Type 목록 조회
     */
    public List<MeasureTypeDto> getAllMeasureTypes() {
        return commonMeasureCategoryRepository.findByUseYnTrueOrderBySortOrderAsc().stream()
                .map(type -> new MeasureTypeDto(
                        type.getId(),
                        type.getCategoryCode(),
                        type.getCategoryName(),
                        type.getSortOrder(),
                        type.getUseYn()))
                .collect(Collectors.toList());
    }

    /**
     * 모든 Measures 목록 조회 (필터링 지원) - 최적화 버전
     * 데이터베이스 레벨에서 필터링하여 성능 개선
     */
    @Transactional(readOnly = true)
    public List<MeasureListDto> getAllMeasures(Long moduleId, Long workstreamId, Long folderId, LocalDateTime startDate,
            LocalDateTime endDate, String searchKeyword, String measureOwner) {
        // MeasureList는 node_measures 테이블에서 직접 조회
        // folderId로 선택된 최상위 폴더 아래의 Measure만 필터링
        // node tree는 HierarchyService의 최적화된 방식으로 계층 구조를 로딩

        // 1. folderId가 있으면 HierarchyService를 통해 해당 폴더 하위의 모든
        // module/workstream/project/initiative ID
        // 수집
        // -> 이것도 DB Query로 한방에 해결하는 것이 좋음 (folder_path 이용)
        List<Long> moduleIds = null;
        List<Long> workstreamIds = null;
        List<Long> projectIds = null;
        List<Long> initiativeIds = null;

        // folderId가 있으면 해당 폴더의 folderPath를 가져와서 hierarchyPath로 필터링
        // 전체 하위 트리를 메모리에 로드하지 않고, Folder의 folderPath만 조회하여 사용
        // 성능 최적화: getHierarchyByFolderId로 전체 하위 트리를 로드하는 방식 제거
        String folderPathPrefix = null;
        if (folderId != null) {
            Folder folder = folderRepository.findById(folderId).orElse(null);
            if (folder != null && folder.getFolderPath() != null) {
                folderPathPrefix = folder.getFolderPath();
            }
        }

        // 페이징 없이 전체 조회 (하위 호환성 유지)
        // 대량 데이터의 경우 Pageable을 사용하는 getAllMeasuresPage 메서드 사용 권장
        Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE, Sort.by("registeredDate").descending());

        // 하위 호환성을 위해 userId를 null로 전달 (권한 체크 없이 조회)
        Page<Measure> measurePage = measureRepository.findAllWithFilters(
                moduleId,
                moduleIds,
                workstreamId,
                workstreamIds,
                projectIds,
                initiativeIds,
                startDate,
                endDate,
                searchKeyword,
                measureOwner,
                folderId, // folderId (Root Folder ID 기반 필터링)
                folderPathPrefix, // folderPathPrefix (hierarchyPath 기반 필터링)
                null, // userId (권한 체크용)
                pageable);

        return measurePage.stream()
                .map(this::convertToMeasureListDto)
                .collect(Collectors.toList());
    }

    /**
     * 모든 Measures 목록 조회 (페이징 지원) - 최적화 버전
     * 
     * 페이징: FE에서 선택한 페이지 사이즈(10, 20, 50) 단위로 조회하며, 페이지 이동 시 API를 호출하여 DB에서 읽어옴
     * 
     * 권한별 조회 조건 (node_measures 테이블 기준):
     * 1. ADMIN 권한: 모든 Measure 정보를 조회 (node_measures 테이블의 모든 데이터)
     * 2. 일반 사용자 (Measure owner, Controller, Module leader, PMO, Board coach 권한):
     * 로그인한 계정의 ID가 node_measures 테이블의 다음 컬럼 중 하나라도 일치하는 Measure를 모두 조회:
     * - Measure owner (measure_owner)
     * - Controller (controller)
     * - Module leader (module_leader)
     * - Board coach (board_coach)
     * - PMO (pmo)
     * 
     * 작성자(Create ID) 기준 조회는 제외함.
     */
    @Transactional(readOnly = true)
    public Page<MeasureListDto> getAllMeasuresPage(
            Long moduleId, Long workstreamId, Long projectId, Long initiativeId,
            Long folderId,
            LocalDateTime startDate, LocalDateTime endDate, String searchKeyword, String measureOwner,
            String userId, boolean isAdmin, Pageable pageable) {

        // folderId가 있으면 해당 폴더 하위의 모든 노드 ID 수집 (HierarchyService 활용)
        // -> Folder Path 기반 최적화 필요. 지금은 기존 로직 사용
        // [Optimization] folder_path 컬럼 추가로 인해, folderId만 전달하면 쿼리에서 LIKE 'path%' 로 처리가능
        // 따라서 여기서 복잡하게 ID를 수집해서 넘길 필요가 없어짐. (Repository 쿼리가 folderId를 지원한다면)
        // findAllWithFilters 쿼리를 확인해보니 folderId 파라미터를 받아서 처리하도록 되어있음.
        // (m.rootFolder.id = :folderId OR m.hierarchyPath LIKE CONCAT('%/', :folderId,
        // '/%'))
        // 하지만 정확한 서브트리 검색을 위해서는 path 기반이 확실함.
        // 여기서는 folderId를 그대로 넘겨서 Repository에서 처리하게 함.

        List<Long> moduleIds = null;
        List<Long> workstreamIds = null;
        List<Long> projectIds = null;
        List<Long> initiativeIds = null;

        // folderId가 있으면 해당 폴더의 folderPath를 가져와서 hierarchyPath로 필터링
        // 전체 하위 트리를 메모리에 로드하지 않고, Folder의 folderPath만 조회하여 사용
        // 성능 최적화: getHierarchyByFolderId로 전체 하위 트리를 로드하는 방식 제거
        String folderPathPrefix = null;
        if (folderId != null) {
            // Folder의 folderPath만 조회 (전체 하위 트리 로드하지 않음)
            Folder folder = folderRepository.findById(folderId).orElse(null);
            if (folder != null && folder.getFolderPath() != null) {
                // folderPath를 hierarchyPath 필터링에 사용
                // 예: folderPath가 "/1/2"이면 hierarchyPath가 "/1/2/%"로 시작하는 Measure만 조회
                folderPathPrefix = folder.getFolderPath();
            }
        }

        // 계층적 필터링: 상위 노드 선택 시 하위 노드의 Measure도 포함
        // moduleId가 선택되면 해당 Module 하위의 모든 Workstream, Project, Initiative에 속한 Measure
        // 조회
        if (moduleId != null) {
            // 해당 Module의 모든 Workstream 조회
            List<com.lge.winx.old.domain.hierarchy.Workstream> workstreams = workstreamRepository
                    .findByModuleIdAndUseYnTrue(moduleId);
            List<Long> workstreamIdList = workstreams.stream()
                    .map(com.lge.winx.old.domain.hierarchy.Workstream::getId)
                    .collect(java.util.stream.Collectors.toList());

            // 모든 Workstream의 Project 조회
            List<com.lge.winx.old.domain.hierarchy.Project> projects = new ArrayList<>();
            if (!workstreamIdList.isEmpty()) {
                projects = projectRepository.findByWorkstreamIdInAndUseYnTrue(workstreamIdList);
            }
            List<Long> projectIdList = projects.stream()
                    .map(com.lge.winx.old.domain.hierarchy.Project::getId)
                    .collect(java.util.stream.Collectors.toList());

            // 모든 Project의 Initiative 조회
            List<com.lge.winx.old.domain.hierarchy.Initiative> initiatives = new ArrayList<>();
            if (!projectIdList.isEmpty()) {
                initiatives = initiativeRepository.findByProjectIdInAndUseYnTrue(projectIdList);
            }
            // Workstream의 Initiative도 조회 (Project가 없는 경우)
            if (!workstreamIdList.isEmpty()) {
                List<com.lge.winx.old.domain.hierarchy.Initiative> wsInitiatives = initiativeRepository
                        .findByWorkstreamIdInAndUseYnTrue(workstreamIdList);
                initiatives.addAll(wsInitiatives);
            }
            List<Long> initiativeIdList = initiatives.stream()
                    .map(com.lge.winx.old.domain.hierarchy.Initiative::getId)
                    .distinct()
                    .collect(java.util.stream.Collectors.toList());

            // moduleId는 그대로 사용하고, 하위 노드 ID들도 함께 사용
            // (해당 Module에 직접 속한 Measure와 하위 노드에 속한 Measure 모두 조회)
            moduleIds = null; // moduleId를 직접 사용하므로 moduleIds는 null
            workstreamIds = workstreamIdList.isEmpty() ? null : workstreamIdList;
            projectIds = projectIdList.isEmpty() ? null : projectIdList;
            initiativeIds = initiativeIdList.isEmpty() ? null : initiativeIdList;
        }
        // workstreamId가 선택되면 해당 Workstream 하위의 모든 Project, Initiative에 속한 Measure 조회
        else if (workstreamId != null) {
            // 해당 Workstream의 모든 Project 조회
            List<com.lge.winx.old.domain.hierarchy.Project> projects = projectRepository
                    .findByWorkstreamIdAndUseYnTrue(workstreamId);
            List<Long> projectIdList = projects.stream()
                    .map(com.lge.winx.old.domain.hierarchy.Project::getId)
                    .collect(java.util.stream.Collectors.toList());

            // 모든 Project의 Initiative 조회
            List<com.lge.winx.old.domain.hierarchy.Initiative> initiatives = new ArrayList<>();
            if (!projectIdList.isEmpty()) {
                initiatives = initiativeRepository.findByProjectIdInAndUseYnTrue(projectIdList);
            }
            // Workstream의 Initiative도 조회 (Project가 없는 경우)
            List<com.lge.winx.old.domain.hierarchy.Initiative> wsInitiatives = initiativeRepository
                    .findByWorkstreamIdAndUseYnTrue(workstreamId);
            initiatives.addAll(wsInitiatives);
            List<Long> initiativeIdList = initiatives.stream()
                    .map(com.lge.winx.old.domain.hierarchy.Initiative::getId)
                    .distinct()
                    .collect(java.util.stream.Collectors.toList());

            // workstreamId는 그대로 사용하고, 하위 노드 ID들도 함께 사용
            // (해당 Workstream에 직접 속한 Measure와 하위 노드에 속한 Measure 모두 조회)
            workstreamIds = null; // workstreamId를 직접 사용하므로 workstreamIds는 null
            projectIds = projectIdList.isEmpty() ? null : projectIdList;
            initiativeIds = initiativeIdList.isEmpty() ? null : initiativeIdList;
        }
        // projectId가 선택되면 해당 Project 하위의 모든 Initiative에 속한 Measure 조회
        else if (projectId != null) {
            // 해당 Project의 모든 Initiative 조회
            List<com.lge.winx.old.domain.hierarchy.Initiative> initiatives = initiativeRepository
                    .findByProjectIdAndUseYnTrue(projectId);
            List<Long> initiativeIdList = initiatives.stream()
                    .map(com.lge.winx.old.domain.hierarchy.Initiative::getId)
                    .collect(java.util.stream.Collectors.toList());

            // projectId는 그대로 사용하고, 하위 노드 ID들도 함께 사용
            // (해당 Project에 직접 속한 Measure와 하위 노드에 속한 Measure 모두 조회)
            projectIds = null; // projectId를 직접 사용하므로 projectIds는 null
            initiativeIds = initiativeIdList.isEmpty() ? null : initiativeIdList;
        }
        // initiativeId가 선택되면 해당 Initiative의 Measure만 조회
        else if (initiativeId != null) {
            if (initiativeIds == null)
                initiativeIds = new ArrayList<>();
            initiativeIds.add(initiativeId);
        }

        log.info(
                "[getAllMeasuresPage] Filter params - moduleId: {}, moduleIds: {}, workstreamId: {}, workstreamIds: {}, projectIds: {}, initiativeIds: {}, folderId: {}",
                moduleId,
                moduleIds != null ? moduleIds.size() + " items: " + moduleIds : "null",
                workstreamId,
                workstreamIds != null ? workstreamIds.size() + " items: " + workstreamIds : "null",
                projectIds != null ? projectIds.size() + " items: " + projectIds : "null",
                initiativeIds != null ? initiativeIds.size() + " items: " + initiativeIds : "null",
                folderId);

        Page<Measure> measurePage = measureRepository.findAllWithFilters(
                moduleId,
                moduleIds,
                workstreamId,
                workstreamIds,
                projectIds,
                initiativeIds,
                startDate,
                endDate,
                searchKeyword,
                measureOwner,
                folderId,
                folderPathPrefix,
                userId,
                pageable);

        return measurePage.map(this::convertToMeasureListDto);
    }

    /**
     * Measure Owner 목록 조회 (중복 제거)
     * folderId를 사용하여 root_folder_id 기반 필터링으로 성능 최적화
     */
    @Transactional(readOnly = true)
    public List<String> getDistinctMeasureOwners(Long moduleId, Long workstreamId, Long projectId, Long initiativeId,
            Long folderId) {
        return measureRepository.findDistinctMeasureOwners(moduleId, workstreamId, projectId, initiativeId, folderId);
    }

    /**
     * Measure를 MeasureListDto로 변환
     */
    private MeasureListDto convertToMeasureListDto(Measure measure) {
        MeasureListDto dto = new MeasureListDto();
        dto.setId(measure.getId());
        dto.setMeasureId(measure.getMeasureId());
        dto.setName(measure.getName());
        dto.setDescription(measure.getDescription());

        dto.setHierarchyPath(measure.getHierarchyPath());
        dto.setFolderDepth(measure.getFolderDepth());

        if (measure.getCreator() != null) {
            dto.setCreatorId(measure.getCreator().getId());
            dto.setCreatorName(measure.getCreator().getName());
        }

        if (measure.getGateLevel() != null) {
            dto.setGateLevel(measure.getGateLevel().getStatusCode());
            dto.setLevelupActionName(measure.getGateLevel().getLevelupActionName());
        }

        if (measure.getMeasureType() != null) {
            dto.setMeasureTypeId(measure.getMeasureType().getId());
            dto.setMeasureTypeName(measure.getMeasureType().getCategoryName());
        }

        if (measure.getModule() != null) {
            dto.setModuleId(measure.getModule().getId());
            dto.setModuleName(measure.getModule().getName());
            if (measure.getModule().getModuleLeader() != null) {
                // dto.setModuleLeaderId(measure.getModule().getModuleLeader().getId());
                // dto.setModuleLeaderName(measure.getModule().getModuleLeader().getName());
            }
        }

        if (measure.getWorkstream() != null) {
            dto.setWorkstreamId(measure.getWorkstream().getId());
            dto.setWorkstreamName(measure.getWorkstream().getName());
        }

        if (measure.getProject() != null) {
            dto.setProjectId(measure.getProject().getId());
            dto.setProjectName(measure.getProject().getName());
        }

        if (measure.getInitiative() != null) {
            dto.setInitiativeId(measure.getInitiative().getId());
            dto.setInitiativeName(measure.getInitiative().getName());
        }

        dto.setMeasureOwner(measure.getMeasureOwner());
        dto.setModuleLeaderId(measure.getModuleLeaderId());
        dto.setController(measure.getControllerId());
        dto.setBoardCoach(measure.getBoardCoachId());

        // Module Leader 이름 조회
        if (measure.getModuleLeaderId() != null && !measure.getModuleLeaderId().trim().isEmpty()) {
            User moduleLeader = userRepository.findByIdWithPermission(measure.getModuleLeaderId()).orElse(null);
            if (moduleLeader != null) {
                dto.setModuleLeaderName(moduleLeader.getName());
            }
        }

        dto.setRegisteredDate(measure.getRegisteredDate());
        dto.setModifiedDate(measure.getModifiedDate());

        return dto;
    }

}
