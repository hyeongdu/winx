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

    @Query("SELECT a FROM Archiving a " +
           "WHERE a.nodeBusinessId = :nodeBusinessId " +
           "AND (:keyword IS NULL OR LOWER(a.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND (:creator IS NULL OR LOWER(a.regId) LIKE LOWER(CONCAT('%', :creator, '%'))) " +
           "ORDER BY a.regDtm DESC")
    Page<Archiving> findByFilters(
            @Param("nodeBusinessId") Long nodeBusinessId,
            @Param("keyword") String keyword,
            @Param("creator") String creator,
            Pageable pageable);
}
