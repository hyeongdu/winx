package com.lge.winx.old.feature.simulation;

import com.lge.winx.old.domain.hierarchy.Folder;
import com.lge.winx.old.domain.hierarchy.Initiative;
import com.lge.winx.old.domain.hierarchy.Module;
import com.lge.winx.old.domain.hierarchy.Project;
import com.lge.winx.old.domain.hierarchy.Workstream;
import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.feature.folder.repository.FolderRepository;
import com.lge.winx.old.feature.node.repository.ModuleRepository;
import com.lge.winx.old.feature.node.repository.WorkstreamRepository;
import com.lge.winx.old.feature.node.repository.ProjectRepository;
import com.lge.winx.old.feature.node.repository.InitiativeRepository;
import com.lge.winx.old.feature.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.lge.winx.old.feature.node.NodeService;

import java.util.Random;
import java.util.List;

@Slf4j
@Service
@Transactional
@RequiredArgsConstructor
public class NodeTestService {

    private final FolderRepository folderRepository;

    private final ModuleRepository moduleRepository;

    private final WorkstreamRepository workstreamRepository;

    private final ProjectRepository projectRepository;

    private final InitiativeRepository initiativeRepository;

    private final UserRepository userRepository;

    private final NodeService nodeService;

    private final Random random = new Random();

    public void createRandomTestMeasures(String userId, Long rootFolderId, int count) {
        // Test 메뉴를 통한 작업은 audit 로그를 남기지 않음
        com.lge.winx.old.feature.audit.AuditService.skipAudit();
        try {
            User creator = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        // Use the provided rootFolderId as the base
        Folder baseRootFolder = folderRepository.findById(rootFolderId)
                .orElseThrow(() -> new RuntimeException("Root folder not found: " + rootFolderId));

        // 1. Create 1~10 random sub-folders
        int subFolderCount = random.nextInt(10) + 1; // 1 to 10
        java.util.List<Folder> subFolders = new java.util.ArrayList<>();

        for (int j = 1; j <= subFolderCount; j++) {
            // Root folder 아래에 folder level이 5 이상은 생성 불가
            int newLevel = baseRootFolder.getLevel() + 1;
            if (newLevel > 5) {
                throw new RuntimeException(
                        "Root folder 아래에 folder level은 최대 5까지만 생성할 수 있습니다. (현재: level " + newLevel + ")");
            }

            Folder subFolder = new Folder();
            subFolder.setName("NodeTest SubFolder " + j);
            subFolder.setDescription("Randomly generated sub-folder");
            subFolder.setParentFolder(baseRootFolder);
            subFolder.setLevel(newLevel);
            subFolder.setUseYn(true);
            subFolder.setCreator(creator);
            subFolder.setSortOrder(j);
            subFolder.setRootFolder(baseRootFolder.getRootFolder());
            // Path logic: parentPath + "/" + id. ID is not known yet.
            // Better to use repository.save then update path, or rely on HierarchyService
            // if possible.
            // But here we do manual save for simpler logic, similar to module creation
            // below.
            // Actually, let's just save it first.
            subFolder = folderRepository.save(subFolder);

            // Update path similar to how HierarchyService does it (simplified)
            // baseRootFolder should have a path.
            if (baseRootFolder.getFolderPath() != null) {
                subFolder.setFolderPath(baseRootFolder.getFolderPath() + "/" + subFolder.getId());
                java.util.zip.CRC32 crc = new java.util.zip.CRC32();
                crc.update(subFolder.getFolderPath().getBytes());
                subFolder.setFolderPathHash(crc.getValue());
                folderRepository.save(subFolder);
            }

            subFolders.add(subFolder);
        }

        // 2. Generate 'count' measures
        for (int i = 1; i <= count; i++) {
            // Randomly select one of the created sub-folders
            Folder selectedSubFolder = subFolders.get(random.nextInt(subFolders.size()));
            createRandomHierarchyForMeasure(i, creator, selectedSubFolder);
        }
        } finally {
            // ThreadLocal 정리
            com.lge.winx.old.feature.audit.AuditService.clearSkipFlag();
        }
    }

    private void createRandomHierarchyForMeasure(int index, User creator, Folder rootFolder) {
        // Random depth:
        // 0: Module -> Measure
        // 1: Module -> Workstream -> Measure
        // 2: Module -> Workstream -> Project -> Measure
        // 3: Module -> Workstream -> Initiative -> Measure
        // 4: Module -> Workstream -> Project -> Initiative -> Measure

        int depth = random.nextInt(5);
        String prefix = "NodeTest";

        // 1. Module (Level 3 or deeper now, since we added a subfolder)
        // Name: {index} (e.g. "1")
        String moduleName = String.valueOf(index);
        Module module = new Module();
        module.setName(moduleName);
        module.setDescription("NodeTest Generated Module");
        module.setFolder(rootFolder); // This is now the sub-folder
        module.setCreator(creator);
        module.setUseYn(true);
        // Set a dummy module leader if required, or use creator
        module.setModuleLeader(creator);
        moduleRepository.save(module);

        if (depth == 0) {
            createMeasure(index, moduleName, module, null, null, null, creator);
            return;
        }

        // 2. Workstream (Level 3)
        // Name: {moduleName}-{index} (actually index is same, so "1-1")
        String wsName = moduleName + "-" + index; // e.g. "1-1"... wait, user said "lower nodes start with parent node
                                                  // number name"
        // If parent is "1", child is "1-1".
        // Actually if we just append "-1" every time it works.
        // It seems "number in ascending order" refers to the 'index' being the base.
        // But for a single chain for measure 'i', the "number" is 'i'.
        // So "1" -> "1-1" -> "1-1-1".

        Workstream workstream = new Workstream();
        workstream.setName(wsName);
        workstream.setDescription("NodeTest Generated Workstream");
        workstream.setModule(module);
        workstream.setCreator(creator);
        workstreamRepository.save(workstream);

        if (depth == 1) {
            createMeasure(index, wsName, null, workstream, null, null, creator);
            return;
        }

        // 3. Project or Initiative?
        // Random choice for depth 2? "Random hierarchy structure"
        // Let's follow a standard path for now or randomize slightly if needed.
        // Let's do:
        // Depth 2: WS -> Project -> Measure
        // Depth 3: WS -> Initiative -> Measure
        // Depth 4: WS -> Project -> Initiative -> Measure

        Project project = null;
        if (depth == 2 || depth == 4) {
            String projectName = wsName + "-" + index; // "1-1-1"
            project = new Project();
            project.setName(projectName);
            project.setDescription("NodeTest Generated Project");
            project.setWorkstream(workstream);
            project.setCreator(creator);
            projectRepository.save(project);

            if (depth == 2) {
                createMeasure(index, projectName, null, null, project, null, creator);
                return;
            }
        }

        Initiative initiative = null;
        if (depth == 3) { // WS -> Initiative
            String iniName = wsName + "-" + index;
            initiative = new Initiative();
            initiative.setName(iniName);
            initiative.setDescription("NodeTest Generated Initiative");
            initiative.setWorkstream(workstream);
            initiative.setCreator(creator);
            initiativeRepository.save(initiative);

            createMeasure(index, iniName, null, null, null, initiative, creator);
            return;
        }

        if (depth == 4) { // Project -> Initiative
            // Project created above
            String iniName = project.getName() + "-" + index; // "1-1-1-1"
            initiative = new Initiative();
            initiative.setName(iniName);
            initiative.setDescription("NodeTest Generated Initiative");
            initiative.setProject(project);
            initiative.setCreator(creator);
            initiativeRepository.save(initiative);

            createMeasure(index, iniName, null, null, null, initiative, creator);
            return;
        }

    }

    private void createMeasure(int index, String parentName, Module mod, Workstream ws, Project prj, Initiative ini,
            User creator) {
        String measureName = parentName + "-" + index; // e.g. "1-1-1-1-1"

        // Use HierarchyService.createNode for Measure to handle all the complicated
        // logic (ID generation, status, etc)
        // HierarchyService.createNode(type, name, desc, parentId, parentType,
        // creatorId, ...)

        String parentType = "";
        Long parentId = null;
        String moduleLeaderId = null;

        if (mod != null) {
            parentType = "module";
            parentId = mod.getId();
            // Need module leader for measure creation logic if parent is module?
            // HierarchyService logic: if parentType=module, it fetches module and gets
            // leader.
        } else if (ws != null) {
            parentType = "workstream";
            parentId = ws.getId();
        } else if (prj != null) {
            parentType = "project";
            parentId = prj.getId();
        } else if (ini != null) {
            parentType = "initiative";
            parentId = ini.getId();
        }

        // Call HierarchyService to creating the measure
        // We need to pass valid IDs for optional fields like controller/boardCoach to
        // avoid errors if strict.
        // Assuming creator can be controller/boardcoach for test.

        nodeService.createNode(
                "measure",
                measureName,
                "NodeTest prefix Measure",
                parentId,
                parentType,
                creator.getId(),
                null, // moduleLeaderId (only needed if creating module, or extracted from parent)
                null, // pmoId
                creator.getId(), // controllerId
                creator.getId(), // boardCoachId
                null // measureOwnerId (will use creator as default)
        );
    }

    /**
     * NodeCreateTest: root folder 밑에 계층 구조를 생성하고 measure를 지정된 개수만큼 생성
     * Module > Workstream > Project(옵션) > Measure
     * 
     * Module Leader: MODULE_LEADER 권한 사용자 중 랜덤 선택
     * Controller: CONTROLLER 권한 사용자 중 랜덤 선택
     * PMO: PMO 권한 사용자 중 랜덤 선택
     * 
     * @param moduleNumber Module 구분 번호
     * @param includeProject Project 노드를 포함할지 여부
     * @param measureCount 생성할 총 Measure 개수
     */
    public void createNodeHierarchyWithMeasures(String userId, Long rootFolderId, int moduleNumber, boolean includeProject, int measureCount) {
        // Test 메뉴를 통한 작업은 audit 로그를 남기지 않음
        com.lge.winx.old.feature.audit.AuditService.skipAudit();
        try {
            User creator = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        Folder rootFolder = folderRepository.findById(rootFolderId)
                .orElseThrow(() -> new RuntimeException("Root folder not found: " + rootFolderId));

        // 권한별 사용자 목록 조회
        List<User> moduleLeaders = userRepository.findByPermissionPermissionNameAndUseYnTrue("MODULE_LEADER");
        List<User> controllers = userRepository.findByPermissionPermissionNameAndUseYnTrue("CONTROLLER");
        List<User> pmoUsers = userRepository.findByPermissionPermissionNameAndUseYnTrue("PMO");
        List<User> measureOwners = userRepository.findByPermissionPermissionNameAndUseYnTrue("MEASURE_OWNER");
        List<User> boardCoaches = userRepository.findByPermissionPermissionNameAndUseYnTrue("BOARD_COACH");

        // 권한별 사용자가 없으면 creator 사용
        if (moduleLeaders.isEmpty()) {
            moduleLeaders = List.of(creator);
        }
        if (controllers.isEmpty()) {
            controllers = List.of(creator);
        }
        if (pmoUsers.isEmpty()) {
            pmoUsers = List.of(creator);
        }
        if (measureOwners.isEmpty()) {
            measureOwners = List.of(creator);
        }
        if (boardCoaches.isEmpty()) {
            boardCoaches = List.of(creator);
        }

        // 1. Module 생성 (root folder에 직접 생성)
        User selectedModuleLeader = moduleLeaders.get(random.nextInt(moduleLeaders.size()));
        Module module = new Module();
        module.setName("Module-" + moduleNumber);
        module.setDescription("NodeCreateTest Generated Module-" + moduleNumber);
        module.setFolder(rootFolder);
        module.setCreator(creator);
        module.setUseYn(true);
        module.setModuleLeader(selectedModuleLeader);
        module = moduleRepository.save(module);

        // 2. Workstream 생성
        Workstream workstream = new Workstream();
        workstream.setName("Workstream-" + moduleNumber);
        workstream.setDescription("NodeCreateTest Generated Workstream-" + moduleNumber);
        workstream.setModule(module);
        workstream.setCreator(creator);
        workstream.setUseYn(true);
        workstream = workstreamRepository.save(workstream);

        // 3. Project 생성 (옵션)
        Project project = null;
        Initiative initiative;
        if (includeProject) {
            project = new Project();
            project.setName("Project-" + moduleNumber);
            project.setDescription("NodeCreateTest Generated Project-" + moduleNumber);
            project.setWorkstream(workstream);
            project.setCreator(creator);
            project.setUseYn(true);
            project = projectRepository.save(project);

            // Project 아래에 Initiative 생성
            initiative = new Initiative();
            initiative.setName("Initiative-" + moduleNumber);
            initiative.setDescription("NodeCreateTest Generated Initiative-" + moduleNumber);
            initiative.setProject(project);
            initiative.setCreator(creator);
            initiative.setUseYn(true);
        } else {
            // Workstream 아래에 Initiative 생성
            initiative = new Initiative();
            initiative.setName("Initiative-" + moduleNumber);
            initiative.setDescription("NodeCreateTest Generated Initiative-" + moduleNumber);
            initiative.setWorkstream(workstream);
            initiative.setCreator(creator);
            initiative.setUseYn(true);
        }
        initiative = initiativeRepository.save(initiative);

        // PMO를 random으로 선택 (모든 Measure에 공통으로 사용)
        User selectedPmo = pmoUsers.get(random.nextInt(pmoUsers.size()));

        // 4. Measure 생성 (총 measureCount 개수만큼)
        for (int i = 1; i <= measureCount; i++) {
            // 각 Measure마다 measureOwner, moduleLeader, controller, boardCoach를 랜덤으로 선택
            User selectedMeasureOwner = measureOwners.get(random.nextInt(measureOwners.size()));
            User measureModuleLeader = moduleLeaders.get(random.nextInt(moduleLeaders.size()));
            User selectedController = controllers.get(random.nextInt(controllers.size()));
            User selectedBoardCoach = boardCoaches.get(random.nextInt(boardCoaches.size()));
            
            String measureName = "Measure-" + moduleNumber + "-" + i;
            log.info("Creating Measure [{}/{}]: {} | measureOwner: {}, moduleLeader: {}, controller: {}, boardCoach: {}", 
                    i, measureCount, measureName, selectedMeasureOwner.getId(), measureModuleLeader.getId(), 
                    selectedController.getId(), selectedBoardCoach.getId());
            nodeService.createNode(
                    "measure",
                    measureName,
                    "NodeCreateTest Generated Measure",
                    initiative.getId(),
                    "initiative",
                    creator.getId(),
                    measureModuleLeader.getId(), // moduleLeaderId
                    selectedPmo.getId(), // pmoId
                    selectedController.getId(), // controllerId
                    selectedBoardCoach.getId(), // boardCoachId
                    selectedMeasureOwner.getId() // measureOwnerId
            );
            log.info("Measure created successfully: {} | measureOwner: {}, moduleLeader: {}, controller: {}, boardCoach: {}", 
                    measureName, selectedMeasureOwner.getId(), measureModuleLeader.getId(), 
                    selectedController.getId(), selectedBoardCoach.getId());
        }
        } finally {
            // ThreadLocal 정리
            com.lge.winx.old.feature.audit.AuditService.clearSkipFlag();
        }
    }
}
