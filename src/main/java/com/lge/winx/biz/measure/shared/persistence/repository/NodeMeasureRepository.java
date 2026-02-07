package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NodeMeasureRepository extends JpaRepository<NodeMeasure, Long> {
    boolean existsByTrackingId(String trackingId);
    Optional<NodeMeasure> findByTrackingId(String trackingId);

    List<NodeMeasure> findByNodeInitiativeIdInAndIsActiveTrue(List<Long> nodeInitiativeIds);

    boolean existsByNodeInitiativeIdAndName(Long initiativeId, String name);

    @Modifying
    @Query("update NodeMeasure n set n.name = :name, n.updId = :updId, n.updDtm = :updDtm where n.id = :id")
    int updateName(@Param("id") Long id,
                   @Param("name") String name,
                   @Param("updId") String updId,
                   @Param("updDtm") LocalDateTime updDtm);

    @Modifying
    @Query("update NodeMeasure n set n.pmoId = :pmoId, " +
            "n.moduleLeaderId = :moduleLeaderId, " +
            "n.moduleControllerId = :moduleControllerId, " +
            "n.boardCoachId = :boardCoachId, " +
            "n.measureOwnerId = :measureOwnerId, " +
            "n.updId = :updId, " +
            "n.updDtm = :updDtm " +
            "where n.id = :id")
    int updateStaffing(@Param("id") Long id,
                       @Param("pmoId") Long pmoId,
                       @Param("moduleLeaderId") Long moduleLeaderId,
                       @Param("moduleControllerId") Long moduleControllerId,
                       @Param("boardCoachId") Long boardCoachId,
                       @Param("measureOwnerId") Long measureOwnerId,
                       @Param("updId") String updId,
                       @Param("updDtm") LocalDateTime updDtm);
}
