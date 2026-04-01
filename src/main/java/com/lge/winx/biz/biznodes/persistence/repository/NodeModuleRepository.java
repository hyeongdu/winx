package com.lge.winx.biz.biznodes.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;

public interface NodeModuleRepository extends JpaRepository<NodeModule, Long> {
    java.util.Optional<NodeModule> findByIdAndIsActiveTrue(Long id);

    List<NodeModule> findByNodeBusinessIdAndIsActiveTrue(Long nodeBusinessId);
    List<NodeModule> findByNodeBusinessIdAndIsActiveTrueAndIsTmpFalseOrderByNameAsc(Long nodeBusinessId);

    List<NodeModule> findByNodeFolderIdAndIsActiveTrue(Long nodeFolderId);

    @Query("select m.id from NodeModule m where m.nodeFolderId = :nodeFolderId and m.isActive = true")
    List<Long> findIdsByNodeFolderIdAndIsActiveTrue(@Param("nodeFolderId") Long nodeFolderId);

    boolean existsByNodeBusinessIdAndNameAndIdNot(Long nodeBusinessId, String name, Long id);

    boolean existsByNodeFolderIdAndNameAndIdNot(Long nodeFolderId, String name, Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update NodeModule m set m.isActive = false, m.updId = :updId, m.updDtm = :updDtm "
            + "where m.id in :ids and m.isActive = true")
    int deactivateByIds(@Param("ids") List<Long> ids,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);
}
