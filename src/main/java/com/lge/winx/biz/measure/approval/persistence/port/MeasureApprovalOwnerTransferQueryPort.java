package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureOwnerTransferApproval;
import java.util.Optional;

/**
 * 권한이관 승인 처리 시 measure_owner_transfer_approval 조회용 Port.
 */
public interface MeasureApprovalOwnerTransferQueryPort {

    Optional<MeasureOwnerTransferApproval> findByMeasureApprovalId(Long measureApprovalId);
}
