package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.application.dto.MeasureOwnerTransferApprovalItemDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferApprovalInfoUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureOwnerTransferApprovalQueryPort;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 목록에 대한 권한이관 승인 정보 일괄 조회 UseCase 구현.
 * <p>
 * One service = one use case.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerTransferApprovalInfoService implements MeasureOwnerTransferApprovalInfoUseCase {

    private final MeasureOwnerTransferApprovalQueryPort measureOwnerTransferApprovalQueryPort;

    @Override
    public Map<Long, MeasureOwnerTransferApprovalItemDto> getApprovalInfo(
            Long businessId,
            String approvalTypeCode,
            List<Long> measureIds,
            Long measureOwner) {
        if (measureIds == null || measureIds.isEmpty()) {
            return Map.of();
        }
        return measureOwnerTransferApprovalQueryPort.findLatestByBusinessAndTypeAndMeasureIds(
                businessId, approvalTypeCode, measureIds, measureOwner);
    }
}
