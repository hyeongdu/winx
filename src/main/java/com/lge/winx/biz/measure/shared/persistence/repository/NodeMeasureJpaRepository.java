package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface NodeMeasureJpaRepository extends JpaRepository<NodeMeasure, Long> {

    Optional<NodeMeasure> findFirstByNodeInitiativeIdOrderByIdAsc(Long nodeInitiativeId);

    /**
     * measure_level_code만 갱신. findById + save 시 1차 캐시의 오래된 필드로 IL1 등이 덮어씌워지는 것을 방지한다.
     */
    @Modifying(clearAutomatically = false, flushAutomatically = true)
    @Query("update NodeMeasure n set n.measureLevelCode = :measureLevelCode, n.updId = :updId, n.updDtm = :updDtm where n.id = :id")
    int updateMeasureLevelCodeById(
            @Param("id") Long id,
            @Param("measureLevelCode") String measureLevelCode,
            @Param("updId") String updId,
            @Param("updDtm") LocalDateTime updDtm);

    /**
     * measure_status_code만 갱신. findById + save 로 인한 스테일 엔티티 전체 저장 방지.
     */
    @Modifying(clearAutomatically = false, flushAutomatically = true)
    @Query("update NodeMeasure n set n.measureStatusCode = :measureStatusCode, n.updId = :updId, n.updDtm = :updDtm where n.id = :id")
    int updateMeasureStatusCodeById(
            @Param("id") Long id,
            @Param("measureStatusCode") String measureStatusCode,
            @Param("updId") String updId,
            @Param("updDtm") LocalDateTime updDtm);
}
