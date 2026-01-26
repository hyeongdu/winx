package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonTaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CommonTaskStatusRepository extends JpaRepository<CommonTaskStatus, Integer> {
    // status_code로 조회 (코드 기반 조회용)
    Optional<CommonTaskStatus> findByStatusCode(String statusCode);
}
