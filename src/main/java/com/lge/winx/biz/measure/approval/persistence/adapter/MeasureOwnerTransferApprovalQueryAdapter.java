package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.MeasureOwnerTransferApprovalItemDto;
import com.lge.winx.biz.measure.approval.application.dto.OwnerTransferRequestItemDto;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureOwnerTransferApprovalQueryPort;
import com.lge.winx.biz.measure.approval.persistence.repository.MeasureOwnerTransferApprovalQueryRepository;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureOwnerTransferApprovalQueryAdapter implements MeasureOwnerTransferApprovalQueryPort {

    private final MeasureOwnerTransferApprovalQueryRepository measureOwnerTransferApprovalQueryRepository;

    @Override
    public Map<Long, MeasureOwnerTransferApprovalItemDto> findLatestByBusinessAndTypeAndMeasureIds(
            Long businessId,
            String approvalTypeCode,
            List<Long> measureIds,
            Long measureOwnerId) {
        List<MeasureApproval> list = measureOwnerTransferApprovalQueryRepository.findForOwnerTransferInfo(
                businessId, approvalTypeCode, measureIds, measureOwnerId);
        // requestDate desc 순이므로, measureId별 첫 번째가 최신 건
        Map<Long, MeasureOwnerTransferApprovalItemDto> result = new LinkedHashMap<>();
        for (MeasureApproval a : list) {
            result.putIfAbsent(a.getNodeMeasureId(), toItemDto(a));
        }
        return result;
    }

    private static MeasureOwnerTransferApprovalItemDto toItemDto(MeasureApproval a) {
        String statusCode = a.getApprovalStatusCode();
        String statusName = statusCode != null ? ComApprovalStatusCode.fromCode(statusCode).getName() : null;
        boolean requestPending = ComApprovalStatusCode.REQUEST.getCode().equals(statusCode);
        return MeasureOwnerTransferApprovalItemDto.builder()
                .measureId(a.getNodeMeasureId())
                .approvalId(a.getId())
                .approvalStatusCode(statusCode)
                .approvalStatusName(statusName)
                .requestPending(requestPending)
                .build();
    }

    @Override
    public List<OwnerTransferRequestItemDto> findRequestOwnerTransfer(Long businessId, Long measureOwnerId) {
        List<Object[]> rows = measureOwnerTransferApprovalQueryRepository.findRequestOwnerTransfer(businessId, measureOwnerId);
        return rows.stream()
                .map(MeasureOwnerTransferApprovalQueryAdapter::toRequestItemDto)
                .collect(Collectors.toList());
    }

    private static OwnerTransferRequestItemDto toRequestItemDto(Object[] row) {
        return OwnerTransferRequestItemDto.builder()
                .measureId(row[0] != null ? ((Number) row[0]).longValue() : null)
                .measureTrackingId(row[1] != null ? row[1].toString() : null)
                .measureName(row[2] != null ? row[2].toString() : null)
                .measureOwnerId(row[3] != null ? ((Number) row[3]).longValue() : null)
                .requestDate(row[4] instanceof LocalDateTime ? (LocalDateTime) row[4] : null)
                .toOwnerId(row[5] != null ? ((Number) row[5]).longValue() : null)
                .build();
    }
}
