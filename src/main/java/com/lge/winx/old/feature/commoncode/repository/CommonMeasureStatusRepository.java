package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonMeasureStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CommonMeasureStatusRepository extends JpaRepository<CommonMeasureStatus, Integer> {
    Optional<CommonMeasureStatus> findByStatusCode(Integer statusCode);
}
