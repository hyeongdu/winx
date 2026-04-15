package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.application.component.ApprovalListItemEnricher;
import com.lge.winx.biz.measure.approval.application.component.ApprovalMyApprovalsSystemLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalListQueryFilterResolver;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRawItem;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApprovalExportUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalListQueryPort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 승인 목록 전체 조회 Service (엑셀 등 내보내기용).
 * <p>
 * 동일 필터·권한 검증으로 페이징 없이 전체 목록을 반환(비활성 Measure 제외 동일, Dropped 포함). 클라이언트에서 JSON → 엑셀 변환.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureApprovalApprovalExportService implements MeasureApprovalApprovalExportUseCase {

    private final MeasureApprovalListQueryPort measureApprovalListQueryPort;
    private final ApprovalListQueryFilterResolver approvalListQueryFilterResolver;
    private final ApprovalListItemEnricher approvalListItemEnricher;
    private final ApprovalMyApprovalsSystemLogRecorder approvalMyApprovalsSystemLogRecorder;

    @Override
    public List<ApprovalListItemDto> getAllApprovalsForExport(ApprovalListRequest request) {
        approvalMyApprovalsSystemLogRecorder.recordExcelDownload(request.getBusinessId());
        ApprovalListQueryFilter filter = approvalListQueryFilterResolver.resolve(request);
        List<ApprovalListRawItem> rawContent = measureApprovalListQueryPort.findAllForExport(filter);
        return approvalListItemEnricher.enrich(rawContent, request.getLang());
    }
}
