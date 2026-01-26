package com.lge.winx.old.feature.folder.repository;

import com.lge.winx.old.domain.hierarchy.FolderMetadata;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface FolderMetadataRepository extends JpaRepository<FolderMetadata, Long> {

    /**
     * level이 1이고 활성화된 최상위 폴더 목록 조회 (정렬 순서, 이름 순)
     */
    List<FolderMetadata> findByLevelAndUseYnOrderBySortOrderAscNameAsc(
            Integer level, Boolean useYn);

    /**
     * 페이징 지원
     */
    Page<FolderMetadata> findByLevelAndUseYnOrderBySortOrderAscNameAsc(
            Integer level, Boolean useYn, Pageable pageable);

    /**
     * 검색 기능
     */
    @Query("SELECT fm FROM FolderMetadata fm " +
            "WHERE fm.level = :level AND fm.useYn = true " +
            "AND (fm.name LIKE %:keyword% OR fm.description LIKE %:keyword%) " +
            "ORDER BY fm.sortOrder ASC, fm.name ASC")
    List<FolderMetadata> searchTopLevelFolders(
            @Param("level") Integer level,
            @Param("keyword") String keyword);

    /**
     * 특정 부모 폴더의 자식 폴더 메타데이터 조회
     */
    List<FolderMetadata> findByParentFolderIdAndUseYnOrderBySortOrderAscNameAsc(
            Long parentFolderId, Boolean useYn);
}
