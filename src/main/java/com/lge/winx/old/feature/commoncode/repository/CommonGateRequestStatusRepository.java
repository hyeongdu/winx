package com.lge.winx.old.feature.commoncode.repository;

import com.lge.winx.old.domain.common.CommonGateRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CommonGateRequestStatusRepository extends JpaRepository<CommonGateRequestStatus, Integer> {
    Optional<CommonGateRequestStatus> findByStatusCode(Integer statusCode);
}
