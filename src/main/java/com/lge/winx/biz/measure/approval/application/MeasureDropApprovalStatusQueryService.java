package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.application.dto.MeasureDropApprovalStatusDto;
import com.lge.winx.biz.measure.approval.application.port.MeasureDropApprovalStatusQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalDropQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 해당 measure에 대한 DROP 승인 요청 상태 조회 Service.
 * <p>
 * 1) 요청(REQUEST) 중인 건이 있으면 그 건 반환.
 * 2) 없으면 가장 마지막에 요청한 승인 건의 statusCode 반환.
 * </p>
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureDropApprovalStatusQueryService implements MeasureDropApprovalStatusQueryUseCase {

    private final MeasureApprovalDropQueryPort measureApprovalDropQueryPort;

    @Override
    public MeasureDropApprovalStatusDto getStatus(Long nodeMeasureId) {
        Optional<MeasureApproval> requestApproval = measureApprovalDropQueryPort.findRequestDropApprovalByNodeMeasureId(nodeMeasureId);
        if (requestApproval.isPresent()) {
            MeasureApproval a = requestApproval.get();
            return MeasureDropApprovalStatusDto.builder()
                    .nodeMeasureId(a.getNodeMeasureId())
                    .measureApprovalId(a.getId())
                    .approvalStatusCode(a.getApprovalStatusCode())
                    .build();
        }
        Optional<MeasureApproval> latestApproval = measureApprovalDropQueryPort.findLatestDropApprovalByNodeMeasureId(nodeMeasureId);
        if (latestApproval.isPresent()) {
            MeasureApproval a = latestApproval.get();
            return MeasureDropApprovalStatusDto.builder()
                    .nodeMeasureId(a.getNodeMeasureId())
                    .measureApprovalId(a.getId())
                    .approvalStatusCode(a.getApprovalStatusCode())
                    .build();
        }
        return MeasureDropApprovalStatusDto.builder()
                .nodeMeasureId(nodeMeasureId)
                .measureApprovalId(null)
                .approvalStatusCode(null)
                .build();
    }
}
