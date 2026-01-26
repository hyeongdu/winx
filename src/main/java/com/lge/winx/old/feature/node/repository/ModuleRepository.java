package com.lge.winx.old.feature.node.repository;

import com.lge.winx.old.domain.hierarchy.Module;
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
public interface ModuleRepository extends JpaRepository<Module, Long> {

    // Module과 moduleLeader를 함께 로드
    @Query("SELECT DISTINCT m FROM Module m LEFT JOIN FETCH m.moduleLeader WHERE m.id = :id")
    Optional<Module> findByIdWithModuleLeader(@Param("id") Long id);

    // 특정 폴더의 모듈 조회 (folder_id 컬럼을 직접 참조, useYn = true만) - 인덱스 최적화 활용
    @Query("SELECT m FROM Module m WHERE m.folder.id = :folderId AND m.useYn = true ORDER BY m.name ASC")
    @QueryHints(@QueryHint(name = "org.hibernate.fetchSize", value = "50"))
    List<Module> findByFolderIdAndUseYnTrue(@Param("folderId") Long folderId);

    // [Optimized] 여러 폴더의 모듈 일괄 조회 (useYn = true만)
    @Query("SELECT m FROM Module m WHERE m.folder.id IN :folderIds AND m.useYn = true ORDER BY m.name ASC")
    List<Module> findByFolderIdInAndUseYnTrue(@Param("folderIds") List<Long> folderIds);

    // 전체 모듈 조회 시 부모 정보(Folder)를 함께 로드 (NodeService용)
    @Query("SELECT DISTINCT m FROM Module m LEFT JOIN FETCH m.folder WHERE m.useYn = true")
    List<Module> findAllWithFolder();

    // Soft Delete 최적화: 직접 UPDATE 쿼리 사용
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Module m SET m.useYn = false WHERE m.id = :id")
    void softDeleteById(@Param("id") Long id);

    // 특정 폴더 아래 특정 이름의 Module 조회 (useYn = true만)
    @Query("SELECT m FROM Module m WHERE m.folder.id = :folderId AND m.name = :name AND m.useYn = true")
    Optional<Module> findByFolderIdAndNameAndUseYnTrue(@Param("folderId") Long folderId, @Param("name") String name);

    // 기존 메서드들 (하위 호환성 유지)
    @Query("SELECT m FROM Module m WHERE m.folder.id = :folderId")
    List<Module> findByFolderId(@Param("folderId") Long folderId);
}
