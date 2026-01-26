package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonGateApproverStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CommonGateApproverStatusRepository extends JpaRepository<CommonGateApproverStatus, Integer> {
    Optional<CommonGateApproverStatus> findByStatusCode(Integer statusCode);
}
