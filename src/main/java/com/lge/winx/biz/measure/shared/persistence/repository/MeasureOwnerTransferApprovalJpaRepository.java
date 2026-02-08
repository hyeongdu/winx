package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureOwnerTransferApproval;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureOwnerTransferApprovalJpaRepository
        extends JpaRepository<MeasureOwnerTransferApproval, Long> {

    Optional<MeasureOwnerTransferApproval> findByMeasureApprovalId(Long measureApprovalId);
}
