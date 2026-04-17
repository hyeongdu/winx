package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferRequestQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureOwnerTransferApprovalQueryPort;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerTransferRequestQueryService implements MeasureOwnerTransferRequestQueryUseCase {

    private final MeasureOwnerTransferApprovalQueryPort measureOwnerTransferApprovalQueryPort;

    @Override
    public List<OwnerTransferRequestItemDto> getRequestList(Long businessId, Long measureOwnerId) {
        if (businessId == null) {
            return List.of();
        }
        return measureOwnerTransferApprovalQueryPort.findRequestOwnerTransfer(businessId, measureOwnerId);
    }

    @Override
    public Optional<OwnerTransferRequestItemDto> getRequestByApprovalId(Long approvalId) {
        if (approvalId == null) {
            return Optional.empty();
        }
        return measureOwnerTransferApprovalQueryPort.findRequestOwnerTransferByApprovalId(approvalId);
    }
}
