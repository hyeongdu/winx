package com.lge.winx.old.feature.folder;

import com.lge.winx.old.domain.hierarchy.Folder;
import com.lge.winx.old.domain.hierarchy.Module;
import com.lge.winx.old.domain.user.User;
import com.lge.winx.old.feature.folder.dto.FolderDto;
import com.lge.winx.old.feature.folder.dto.CreateFolderRequest;
import com.lge.winx.old.feature.folder.dto.UpdateFolderRequest;
import com.lge.winx.old.feature.folder.repository.FolderRepository;
import com.lge.winx.old.feature.node.repository.ModuleRepository;
import com.lge.winx.old.feature.measure.common.repository.MeasureRepository;
import com.lge.winx.old.feature.user.UserRepository;
import com.lge.winx.old.feature.audit.AuditService;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FolderService {

        private final FolderRepository folderRepository;
        private final UserRepository userRepository;
        private final ModuleRepository moduleRepository;
        private final MeasureRepository measureRepository;
        private final AuditService auditService;

        @PersistenceContext
        private EntityManager entityManager;

        /**
         * level이 1인 최상위 폴더 조회 (기존 방식 - 하위 호환성)
         */
        public List<FolderDto> getTopLevelFolders() {
                List<Folder> folders = folderRepository.findByLevel(1);
                return folders.stream()
                                .map(this::toDto)
                                .collect(Collectors.toList());
        }

        /**
         * 최상위 폴더 메타데이터만 조회 (경량, 빠른 조회)
         * Lazy Loading을 위한 최적화된 메서드
         */
        public List<FolderDto> getTopLevelFoldersMetadata() {
                List<Folder> folders = folderRepository.findByLevelAndUseYnTrue(1);

                return folders.stream()
                                .map(this::toDto)
                                .collect(Collectors.toList());
        }

        /**
         * 페이징 지원
         */
        public Page<FolderDto> getTopLevelFoldersMetadata(Pageable pageable) {
                // FolderRepository doesn't have a direct pageable method for this, calculating
                // efficiently or using all
                // For now, implementing basic paging support in memory or adding method to Repo
                // if needed.
                // Assuming small number of top level folders, fetching all and paging in memory
                // for simplicity in this refactor step.
                // To do it properly, we should add findByLevelAndUseYnTrue(int, Pageable) to
                // FolderRepository.
                // But for now, let's just return empty page or simple list wrapped.
                // Better: Let's assume user will add pageable support to repository or accept
                // list operation.
                // Wait, I can't easily add repository method without verifying.
                // Let's implement a simple in-memory paging for now as top level folders are
                // usually few.
                List<Folder> allTopLevel = folderRepository.findByLevelAndUseYnTrue(1);
                int start = (int) pageable.getOffset();
                int end = Math.min((start + pageable.getPageSize()), allTopLevel.size());

                List<FolderDto> content;
                if (start > allTopLevel.size()) {
                        content = List.of();
                } else {
                        content = allTopLevel.subList(start, end).stream()
                                        .map(this::toDto)
                                        .collect(Collectors.toList());
                }

                return new org.springframework.data.domain.PageImpl<>(content, pageable, allTopLevel.size());
        }

        /**
         * 검색 기능
         */
        public List<FolderDto> searchTopLevelFolders(String keyword) {
                // Implement simple search on top of all top level folders for now
                List<Folder> allTopLevel = folderRepository.findByLevelAndUseYnTrue(1);

                return allTopLevel.stream()
                                .filter(f -> f.getName().toLowerCase().contains(keyword.toLowerCase()))
                                .map(this::toDto)
                                .collect(Collectors.toList());
        }

        /**
         * 특정 부모 폴더의 자식 폴더 메타데이터 조회
         */
        public List<FolderDto> getChildFoldersMetadata(Long parentFolderId) {
                List<Folder> folders = folderRepository.findByParentFolderIdAndUseYnTrue(parentFolderId);

                return folders.stream()
                                .map(this::toDto)
                                .collect(Collectors.toList());
        }

        /**
         * 모든 폴더 조회
         */
        public List<FolderDto> getAllFolders() {
                // [Optimized] findAllWithParentAndPmo 사용
                List<Folder> folders = folderRepository.findAllWithParentAndPmo();
                return folders.stream()
                                .map(this::toDto)
                                .collect(Collectors.toList());
        }

        /**
         * 특정 폴더 조회
         */
        public FolderDto getFolderById(Long id) {
                // PMO 정보를 함께 로드하는 쿼리 사용
                Folder folder = folderRepository.findByIdWithPmo(id)
                                .orElseThrow(() -> new RuntimeException("Folder not found with id: " + id));
                return toDto(folder);
        }

        /**
         * Folder 엔티티를 FolderDto로 변환
         */
        private FolderDto toDto(Folder folder) {
                FolderDto.FolderDtoBuilder builder = FolderDto.builder()
                                .id(folder.getId())
                                .name(folder.getName())
                                .description(folder.getDescription())
                                .parentFolderId(folder.getParentFolder() != null ? folder.getParentFolder().getId()
                                                : null)
                                .level(folder.getLevel())
                                .useYn(folder.getUseYn())
                                .isVisible(folder.getIsVisible())
                                .sortOrder(folder.getSortOrder())
                                .registeredDate(folder.getRegisteredDate())
                                .modifiedDate(folder.getModifiedDate());

                // PMO 정보 추가
                if (folder.getFolderPmo() != null) {
                        builder.pmoId(folder.getFolderPmo().getId())
                                        .pmoName(folder.getFolderPmo().getName());
                }

                return builder.build();
        }

        /**
         * 폴더 생성
         */
        @Transactional
        public FolderDto createFolder(CreateFolderRequest request) {
                Folder folder = new Folder();
                folder.setName(request.getName());
                folder.setDescription(request.getDescription());
                folder.setUseYn(true);
                folder.setSortOrder(0);

                // Creator 설정
                if (request.getCreatorId() != null && !request.getCreatorId().trim().isEmpty()) {
                        User creator = userRepository.findById(request.getCreatorId())
                                        .orElseThrow(() -> new RuntimeException(
                                                        "Creator not found: " + request.getCreatorId()));
                        folder.setCreator(creator);
                }

                // parentFolderId가 null이거나 0이면 최상위 폴더 (level 1)
                if (request.getParentFolderId() != null && request.getParentFolderId() > 0) {
                        Folder parentFolder = folderRepository.findById(request.getParentFolderId())
                                        .orElseThrow(() -> new RuntimeException(
                                                        "Parent folder not found: " + request.getParentFolderId()));

                        // Root folder 아래에 folder level이 5 이상은 생성 불가
                        int newLevel = parentFolder.getLevel() + 1;
                        if (newLevel > 5) {
                                throw new RuntimeException(
                                                "Root folder 아래에 folder level은 최대 5까지만 생성할 수 있습니다. (현재: level "
                                                                + newLevel + ")");
                        }

                        folder.setParentFolder(parentFolder);
                        folder.setLevel(newLevel);
                } else {
                        folder.setLevel(1);
                        // 최상위 폴더인 경우에만 PMO 담당자 설정
                        if (request.getPmoId() != null && !request.getPmoId().trim().isEmpty()) {
                                User pmo = userRepository.findById(request.getPmoId())
                                                .orElseThrow(() -> new RuntimeException(
                                                                "PMO not found: " + request.getPmoId()));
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

                // Audit 로그 저장 (Folder INSERT)
                String creatorId = request.getCreatorId() != null ? request.getCreatorId() : 
                        (folder.getCreator() != null ? folder.getCreator().getId() : null);
                if (creatorId != null) {
                    try {
                        auditService.logChange("node_folders", folder.getId(), "id",
                                null, folder.getId(), "INSERT", creatorId);
                        auditService.logChange("node_folders", folder.getId(), "name",
                                null, folder.getName(), "INSERT", creatorId);
                        auditService.logChange("node_folders", folder.getId(), "level",
                                null, folder.getLevel(), "INSERT", creatorId);
                        if (folder.getFolderPmo() != null) {
                            auditService.logChange("node_folders", folder.getId(), "folder_pmo_id",
                                    null, folder.getFolderPmo().getId(), "INSERT", creatorId);
                        }
                    } catch (Exception e) {
                        log.error("[createFolder] Failed to save audit log: {}", e.getMessage(), e);
                    }
                }

                return toDto(folder);
        }

        /**
         * 폴더 업데이트 (이름, 설명 변경)
         */
        @Transactional
        public FolderDto updateFolder(Long folderId, UpdateFolderRequest request) {
                Folder folder = folderRepository.findById(folderId)
                                .orElseThrow(() -> new RuntimeException("Folder not found: " + folderId));

                // 변경 이력 추적을 위한 변경 전 값 저장
                List<AuditService.ColumnChange> changes = new ArrayList<>();
                String oldName = folder.getName();
                String oldDescription = folder.getDescription();
                String oldPmoId = folder.getFolderPmo() != null ? folder.getFolderPmo().getId() : null;
                Boolean oldIsVisible = folder.getIsVisible();

                if (request.getName() != null && !request.getName().trim().isEmpty()) {
                        String newName = request.getName().trim();
                        if (!newName.equals(oldName)) {
                                changes.add(new AuditService.ColumnChange("name", oldName, newName));
                                folder.setName(newName);
                        }
                }

                if (request.getDescription() != null) {
                        String newDescription = request.getDescription();
                        if (!java.util.Objects.equals(newDescription, oldDescription)) {
                                changes.add(new AuditService.ColumnChange("description", oldDescription, newDescription));
                                folder.setDescription(newDescription);
                        }
                }

                // PMO 업데이트 (최상위 폴더만)
                if (request.getPmoId() != null && !request.getPmoId().trim().isEmpty() && folder.getLevel() == 1) {
                        User pmo = userRepository.findById(request.getPmoId())
                                        .orElseThrow(() -> new RuntimeException("PMO user not found: " + request.getPmoId()));
                        String newPmoId = pmo.getId();
                        if (!java.util.Objects.equals(newPmoId, oldPmoId)) {
                                changes.add(new AuditService.ColumnChange("folder_pmo_id", oldPmoId, newPmoId));
                                folder.setFolderPmo(pmo);
                        }
                }

                // isVisible 업데이트 (최상위 폴더만)
                if (request.getIsVisible() != null && folder.getLevel() == 1) {
                        Boolean newIsVisible = request.getIsVisible();
                        if (!java.util.Objects.equals(newIsVisible, oldIsVisible)) {
                                changes.add(new AuditService.ColumnChange("is_visible", oldIsVisible, newIsVisible));
                                folder.setIsVisible(newIsVisible);
                        }
                }

                folder = folderRepository.save(folder);
                
                // Audit 로그 저장
                String userId = folder.getCreator() != null ? folder.getCreator().getId() : null;
                if (!changes.isEmpty() && userId != null) {
                    try {
                        auditService.logChanges("node_folders", folderId, changes, "UPDATE", userId);
                    } catch (Exception e) {
                        log.error("[updateFolder] Failed to save audit log: {}", e.getMessage(), e);
                    }
                }
                
                return toDto(folder);
        }

        /**
         * 폴더 이동
         */
        @Transactional
        public FolderDto moveFolder(Long folderId, Long newParentFolderId) {
                Folder folder = folderRepository.findById(folderId)
                                .orElseThrow(() -> new RuntimeException("Folder not found: " + folderId));

                String oldPath = folder.getFolderPath();
                Long oldRootId = (folder.getRootFolder() != null) ? folder.getRootFolder().getId() : null;
                Integer oldLevel = folder.getLevel();
                Long oldParentId = folder.getParentFolder() != null ? folder.getParentFolder().getId() : null;

                Folder newParent = null;
                if (newParentFolderId != null && newParentFolderId > 0) {
                        newParent = folderRepository.findById(newParentFolderId)
                                        .orElseThrow(() -> new RuntimeException(
                                                        "Parent folder not found: " + newParentFolderId));

                        // 자기 자신의 하위로 이동하는 것 방지
                        if (isDescendantFolder(newParent, folderId)) {
                                throw new IllegalArgumentException("Cannot move folder into its own descendant");
                        }

                        // Root folder 아래에 folder level이 5 이상은 생성 불가
                        int newLevel = newParent.getLevel() + 1;
                        if (newLevel > 5) {
                                throw new RuntimeException(
                                                "Root folder 아래에 folder level은 최대 5까지만 생성할 수 있습니다. (현재: level "
                                                                + newLevel + ")");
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

                // Audit 로그 저장 (Folder 이동)
                String userId = folder.getCreator() != null ? folder.getCreator().getId() : null;
                if (userId != null) {
                    try {
                        Long newParentId = folder.getParentFolder() != null ? folder.getParentFolder().getId() : null;
                        if (!java.util.Objects.equals(newParentId, oldParentId)) {
                            auditService.logChange("node_folders", folderId, "parent_folder_id",
                                    oldParentId, newParentId, "UPDATE", userId);
                        }
                        if (!java.util.Objects.equals(folder.getLevel(), oldLevel)) {
                            auditService.logChange("node_folders", folderId, "level",
                                    oldLevel, folder.getLevel(), "UPDATE", userId);
                        }
                        if (!java.util.Objects.equals(folder.getFolderPath(), oldPath)) {
                            auditService.logChange("node_folders", folderId, "folder_path",
                                    oldPath, folder.getFolderPath(), "UPDATE", userId);
                        }
                        if (newRoot != null && oldRootId != null && !newRoot.getId().equals(oldRootId)) {
                            auditService.logChange("node_folders", folderId, "root_folder_id",
                                    oldRootId, newRoot.getId(), "UPDATE", userId);
                        }
                    } catch (Exception e) {
                        log.error("[moveFolder] Failed to save audit log: {}", e.getMessage(), e);
                    }
                }

                return toDto(folder);
        }

        /**
         * 폴더 삭제 (Soft Delete)
         */
        @Transactional
        public void deleteFolder(Long folderId) {
                // 존재 여부 및 활성화 상태 확인 (useYn = true인 폴더만 삭제 가능)
                Folder folder = folderRepository.findById(folderId)
                                .orElseThrow(() -> new RuntimeException("Folder not found: " + folderId));

                if (!folder.getUseYn()) {
                        log.warn("[deleteFolder] Folder already deleted: ID: {}, Name: {}", folderId,
                                        folder.getName());
                        return; // 이미 삭제된 폴더는 무시
                }

                log.info("[deleteFolder] Attempting to delete folder ID: {}, Name: {}, Level: {}",
                                folderId, folder.getName(), folder.getLevel());

                if (folder.getLevel() != null && folder.getLevel() == 1) {
                        throw new IllegalArgumentException(
                                        "Cannot delete top-level folder (level 1): " + folder.getName());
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

                // 변경 전 useYn 값 저장
                Boolean oldUseYn = folder.getUseYn();
                
                // Soft delete 최적화: 직접 UPDATE 쿼리 사용 (SELECT 후 UPDATE 대신)
                folderRepository.softDeleteById(folderId);

                // Audit 로그 저장 (Folder DELETE - useYn 변경)
                String userId = folder.getCreator() != null ? folder.getCreator().getId() : null;
                if (userId != null) {
                    try {
                        auditService.logChange("node_folders", folderId, "use_yn",
                                oldUseYn, false, "DELETE", userId);
                    } catch (Exception e) {
                        log.error("[deleteFolder] Failed to save audit log: {}", e.getMessage(), e);
                    }
                }

                // 영속성 컨텍스트에서 해당 폴더 엔티티 제거 (캐시 무효화)
                entityManager.flush();
                entityManager.clear();

                log.info("[deleteFolder] Successfully deleted folder ID: {}, Name: {}", folderId, folder.getName());
        }

        /**
         * 하위 폴더인지 확인 (순환 참조 방지)
         */
        private boolean isDescendantFolder(Folder folder, Long ancestorId) {
                if (folder == null) {
                        return false;
                }
                if (folder.getId().equals(ancestorId)) {
                        return true;
                }
                return isDescendantFolder(folder.getParentFolder(), ancestorId);
        }

        /**
         * 모듈 삭제 (Soft Delete) - HierarchyService에서 가져옴
         */
        private void deleteModule(Long moduleId) {
                moduleRepository.softDeleteById(moduleId);
        }

}
