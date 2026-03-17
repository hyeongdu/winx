package com.lge.winx.biz.freezing.persistence.repository;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DeadlineSettingRepository extends JpaRepository<DeadlineSetting, Long> {

    @Query("SELECT d FROM DeadlineSetting d WHERE d.isActive = true ORDER BY d.nodeBusinessId")
    List<DeadlineSetting> findAllActive();

    @Query("SELECT d FROM DeadlineSetting d WHERE d.isActive = true AND d.nodeBusinessId = :nodeBusinessId")
    List<DeadlineSetting> findByIsActiveTrue(@Param("nodeBusinessId") Long nodeBusinessId);

    @Query("SELECT d FROM DeadlineSetting d WHERE d.year = :year AND d.month = :month AND d.isActive = true AND d.nodeBusinessId = :nodeBusinessId")
    List<DeadlineSetting> findActiveByYearAndMonth(@Param("year") Integer year, @Param("month") Integer month,
            @Param("nodeBusinessId") Long nodeBusinessId);

    @Modifying
    @Query("UPDATE DeadlineSetting d SET d.isActive = false, d.updDtm = CURRENT_TIMESTAMP WHERE d.isActive = true")
    int deactivateAllActiveSettings();

    @Modifying
    @Query("UPDATE DeadlineSetting d SET d.isActive = false, d.updDtm = CURRENT_TIMESTAMP WHERE d.year = :year AND d.month = :month AND d.isActive = true AND d.nodeBusinessId = :nodeBusinessId")
    int deactivateActiveSettingsByYearAndMonth(@Param("year") Integer year, @Param("month") Integer month,
            @Param("nodeBusinessId") Long nodeBusinessId);

    @Query(value = "SELECT d FROM DeadlineSetting d WHERE d.nodeBusinessId = :nodeBusinessId ORDER BY d.regDtm DESC", countQuery = "SELECT count(d) FROM DeadlineSetting d WHERE d.nodeBusinessId = :nodeBusinessId")
    Page<DeadlineSetting> findAllHistory(Pageable pageable, @Param("nodeBusinessId") Long nodeBusinessId);

}
