package com.lge.winx.biz.archiving.persistence.repository;

import com.lge.winx.biz.archiving.persistence.entity.Archiving;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ArchivingRepository extends JpaRepository<Archiving, Long> {

    List<Archiving> findAllByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonth(
            Long nodeBusinessId, String captureForecastYear, String captureForecastMonth);

    @Query(value =
            "SELECT a.* FROM archiving a " +
            "LEFT JOIN system_user u ON CAST(a.reg_id AS SIGNED) = u.id " +
            "WHERE a.node_business_id = :nodeBusinessId " +
            "AND (:keyword IS NULL OR LOWER(a.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "AND (:creator IS NULL OR LOWER(u.name) LIKE LOWER(CONCAT('%', :creator, '%'))) " +
            "ORDER BY a.reg_dtm DESC",
            countQuery =
            "SELECT COUNT(*) FROM archiving a " +
            "LEFT JOIN system_user u ON CAST(a.reg_id AS SIGNED) = u.id " +
            "WHERE a.node_business_id = :nodeBusinessId " +
            "AND (:keyword IS NULL OR LOWER(a.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "AND (:creator IS NULL OR LOWER(u.name) LIKE LOWER(CONCAT('%', :creator, '%')))",
            nativeQuery = true)
    Page<Archiving> findByFilters(
            @Param("nodeBusinessId") Long nodeBusinessId,
            @Param("keyword") String keyword,
            @Param("creator") String creator,
            Pageable pageable);
}
