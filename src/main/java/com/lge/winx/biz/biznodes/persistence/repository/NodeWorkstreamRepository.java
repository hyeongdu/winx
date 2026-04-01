package com.lge.winx.biz.biznodes.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;

public interface NodeWorkstreamRepository extends JpaRepository<NodeWorkstream, Long> {
    java.util.Optional<NodeWorkstream> findByIdAndIsActiveTrue(Long id);

    List<NodeWorkstream> findByNodeModuleIdInAndIsActiveTrue(List<Long> nodeModuleIds);
    List<NodeWorkstream> findByNodeModuleIdAndIsActiveTrueAndIsTmpFalseOrderByNameAsc(Long nodeModuleId);

    @Query("select w.id from NodeWorkstream w where w.nodeModuleId in :nodeModuleIds and w.isActive = true")
    List<Long> findIdsByNodeModuleIdInAndIsActiveTrue(@Param("nodeModuleIds") List<Long> nodeModuleIds);

    boolean existsByNodeModuleIdAndNameAndIdNot(Long nodeModuleId, String name, Long id);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update NodeWorkstream w set w.isActive = false, w.updId = :updId, w.updDtm = :updDtm "
            + "where w.id in :ids and w.isActive = true")
    int deactivateByIds(@Param("ids") List<Long> ids,
                        @Param("updId") String updId,
                        @Param("updDtm") LocalDateTime updDtm);
}
