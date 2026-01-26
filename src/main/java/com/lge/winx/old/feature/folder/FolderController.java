package com.lge.winx.old.feature.folder;

import com.lge.winx.old.feature.folder.dto.FolderDto;
import com.lge.winx.old.feature.folder.dto.CreateFolderRequest;
import com.lge.winx.old.feature.folder.dto.UpdateFolderRequest;
import com.lge.winx.old.feature.folder.dto.MoveFolderRequest;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/folders")
@RequiredArgsConstructor
public class FolderController {

    private final FolderService folderService;

    /**
     * level이 1인 최상위 폴더 조회 (기존 방식 - 하위 호환성)
     * GET /api/folders/top-level
     */
    @GetMapping("/top-level")
    public ResponseEntity<List<FolderDto>> getTopLevelFolders() {
        List<FolderDto> folders = folderService.getTopLevelFolders();
        return ResponseEntity.ok(folders);
    }

    /**
     * 최상위 폴더 메타데이터만 조회 (경량, 빠른 조회)
     * GET /api/folders/top-level/metadata
     */
    @GetMapping("/top-level/metadata")
    public ResponseEntity<List<FolderDto>> getTopLevelFoldersMetadata() {
        List<FolderDto> folders = folderService.getTopLevelFoldersMetadata();
        return ResponseEntity.ok(folders);
    }

    /**
     * 페이징 지원
     * GET /api/folders/top-level/metadata/page?page=0&size=20
     */
    @GetMapping("/top-level/metadata/page")
    public ResponseEntity<Page<FolderDto>> getTopLevelFoldersMetadataPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<FolderDto> folders = folderService.getTopLevelFoldersMetadata(pageable);
        return ResponseEntity.ok(folders);
    }

    /**
     * 검색 기능
     * GET /api/folders/top-level/search?keyword=검색어
     */
    @GetMapping("/top-level/search")
    public ResponseEntity<List<FolderDto>> searchTopLevelFolders(
            @RequestParam String keyword) {
        List<FolderDto> folders = folderService.searchTopLevelFolders(keyword);
        return ResponseEntity.ok(folders);
    }

    /**
     * 특정 부모 폴더의 자식 폴더 메타데이터 조회
     * GET /api/folders/{parentId}/children/metadata
     */
    @GetMapping("/{parentId}/children/metadata")
    public ResponseEntity<List<FolderDto>> getChildFoldersMetadata(
            @PathVariable Long parentId) {
        List<FolderDto> folders = folderService.getChildFoldersMetadata(parentId);
        return ResponseEntity.ok(folders);
    }

    /**
     * 모든 폴더 조회
     * GET /api/folders
     */
    @GetMapping
    public ResponseEntity<List<FolderDto>> getAllFolders() {
        List<FolderDto> folders = folderService.getAllFolders();
        return ResponseEntity.ok(folders);
    }

    /**
     * 특정 폴더 조회
     * GET /api/folders/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<FolderDto> getFolderById(@PathVariable Long id) {
        FolderDto folder = folderService.getFolderById(id);
        return ResponseEntity.ok(folder);
    }

    /**
     * 폴더 생성
     * POST /api/folders
     */
    @PostMapping
    public ResponseEntity<FolderDto> createFolder(
            @RequestBody CreateFolderRequest request,
            HttpServletRequest httpRequest) {
        try {
            // Creator ID를 request에서 가져오기
            String creatorId = (String) httpRequest.getAttribute("userId");
            if (creatorId != null) {
                request.setCreatorId(creatorId);
            }

            FolderDto folder = folderService.createFolder(request);
            return ResponseEntity.status(HttpStatus.CREATED).body(folder);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 폴더 업데이트 (이름, 설명 변경)
     * PUT /api/folders/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<FolderDto> updateFolder(
            @PathVariable Long id,
            @RequestBody UpdateFolderRequest request) {
        try {
            FolderDto folder = folderService.updateFolder(id, request);
            return ResponseEntity.ok(folder);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 폴더 이동
     * PUT /api/folders/{id}/move
     */
    @PutMapping("/{id}/move")
    public ResponseEntity<FolderDto> moveFolder(
            @PathVariable Long id,
            @RequestBody MoveFolderRequest request) {
        try {
            FolderDto folder = folderService.moveFolder(id, request.getNewParentFolderId());
            return ResponseEntity.ok(folder);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    /**
     * 폴더 삭제 (Soft Delete)
     * DELETE /api/folders/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFolder(@PathVariable Long id) {
        try {
            folderService.deleteFolder(id);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
