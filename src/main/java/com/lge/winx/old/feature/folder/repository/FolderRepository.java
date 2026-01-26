package com.lge.winx.old.feature.folder.repository;

import com.lge.winx.old.domain.hierarchy.Folder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.QueryHint;
import java.util.List;
import java.util.Optional;

@Repository
public interface FolderRepository extends JpaRepository<Folder, Long> {

    // level이 1인 최상위 폴더 조회 (useYn = true만, 정렬 포함)
    @Query("SELECT f FROM Folder f WHERE f.level = :level AND f.useYn = true ORDER BY f.sortOrder ASC, f.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Folder> findByLevelAndUseYnTrue(@Param("level") Integer level);

    // parentFolderId가 null인 최상위 폴더 조회 (useYn = true만, 정렬 포함)
    @Query("SELECT f FROM Folder f WHERE f.parentFolder IS NULL AND f.useYn = true ORDER BY f.sortOrder ASC, f.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Folder> findByParentFolderIsNullAndUseYnTrue();

    // 특정 부모 폴더의 자식 폴더 조회 (useYn = true만, 정렬 포함) - 인덱스 최적화 활용
    @Query("SELECT f FROM Folder f WHERE f.parentFolder.id = :parentFolderId AND f.useYn = true ORDER BY f.sortOrder ASC, f.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Folder> findByParentFolderIdAndUseYnTrue(@Param("parentFolderId") Long parentFolderId);

    // 특정 부모 폴더 아래에서 이름으로 폴더 찾기 (useYn = true만)
    @Query("SELECT f FROM Folder f WHERE f.parentFolder.id = :parentFolderId AND f.name = :name AND f.useYn = true")
    Optional<Folder> findByParentFolderIdAndNameAndUseYnTrue(@Param("parentFolderId") Long parentFolderId,
            @Param("name") String name);

    // 전체 폴더 조회 시 부모 폴더 정보를 함께 로드 (HierarchyService용)
    @Query("SELECT DISTINCT f FROM Folder f LEFT JOIN FETCH f.parentFolder WHERE f.useYn = true")
    List<Folder> findAllWithParent();

    // [Optimized] 전체 폴더 조회 시 부모 폴더와 PMO 정보를 함께 로드 (N+1 방지)
    @Query("SELECT DISTINCT f FROM Folder f LEFT JOIN FETCH f.parentFolder LEFT JOIN FETCH f.folderPmo WHERE f.useYn = true")
    List<Folder> findAllWithParentAndPmo();

    // [Optimized] 여러 부모 폴더의 자식 폴더 일괄 조회
    @Query("SELECT f FROM Folder f WHERE f.parentFolder.id IN :parentIds AND f.useYn = true ORDER BY f.sortOrder ASC, f.name ASC")
    List<Folder> findByParentFolderIdInAndUseYnTrue(@Param("parentIds") List<Long> parentIds);

    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용 (SELECT 후 UPDATE 대신)
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Folder f SET f.useYn = false WHERE f.id = :id")
    void softDeleteById(@Param("id") Long id);

    // 기존 메서드들 (하위 호환성 유지)
    List<Folder> findByLevel(Integer level);

    List<Folder> findByParentFolderIsNull();

    List<Folder> findByParentFolderId(Long parentFolderId);

    // [New] 경로 기반 하위 폴더 조회 (useYn = true만)
    @Query("SELECT f FROM Folder f WHERE f.folderPath LIKE CONCAT(:prefix, '%') AND f.useYn = true")
    List<Folder> findByFolderPathStartingWith(@Param("prefix") String prefix);

    // [New] 경로 기반 하위 폴더 조회 (path_hash 활용 가능 시 추가)

    // [New] Root Folder ID로 조회 (useYn = true만)
    @Query("SELECT f FROM Folder f WHERE f.rootFolder.id = :rootFolderId AND f.useYn = true")
    List<Folder> findByRootFolderId(@Param("rootFolderId") Long rootFolderId);

    // ID로 조회하되 useYn = true인 것만 (기본 findById 대신 사용)
    @Query("SELECT f FROM Folder f WHERE f.id = :id AND f.useYn = true")
    Optional<Folder> findByIdAndUseYnTrue(@Param("id") Long id);

    // ID로 조회하되 PMO 정보를 함께 로드 (편집 모달용)
    @Query("SELECT DISTINCT f FROM Folder f LEFT JOIN FETCH f.folderPmo WHERE f.id = :id")
    Optional<Folder> findByIdWithPmo(@Param("id") Long id);

    // [New] 경로 Prefix 일괄 업데이트 (폴더 이동 시)
    @Modifying
    @Query("UPDATE Folder f SET f.folderPath = REPLACE(f.folderPath, :oldPrefix, :newPrefix) WHERE f.folderPath LIKE CONCAT(:oldPrefix, '%') AND f.useYn = true")
    void updateFolderPathPrefix(@Param("oldPrefix") String oldPrefix, @Param("newPrefix") String newPrefix);

    // [New] Root Folder ID 일괄 업데이트
    @Modifying
    @Query("UPDATE Folder f SET f.rootFolder.id = :newRootId WHERE f.rootFolder.id = :oldRootId AND f.useYn = true")
    void updateRootFolderId(@Param("oldRootId") Long oldRootId, @Param("newRootId") Long newRootId);

    // [New] 경로 기반 Root Folder ID 일괄 업데이트 (서브트리 이동 시)
    @Modifying
    @Query("UPDATE Folder f SET f.rootFolder.id = :newRootId WHERE f.folderPath LIKE CONCAT(:prefix, '%') AND f.useYn = true")
    void updateRootFolderIdByPathPrefix(@Param("prefix") String prefix, @Param("newRootId") Long newRootId);
}
