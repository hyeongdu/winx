package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.api.dto.NodeStaffingContextResponse;
import com.lge.winx.biz.biznodes.api.mapper.NodeStaffingContextMapper;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingContextDto;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityStaffingResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityStaffingQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureSecurityStaffingQueryService implements MeasureSecurityStaffingQueryUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeStaffingContextQueryUseCase nodeStaffingContextQueryUseCase;

    @Override
    public MeasureSecurityStaffingResponse getStaffing(Long businessId, Long measureId, String lang) {
        requireMeasureInBusiness(businessId, measureId);
        NodeStaffingContextDto context =
                nodeStaffingContextQueryUseCase.getContext(NodeType.MEASURE.value(), measureId, lang);
        NodeStaffingContextResponse mapped = NodeStaffingContextMapper.toResponse(context);
        return new MeasureSecurityStaffingResponse(mapped.getStaffing());
    }

    private void requireMeasureInBusiness(Long businessId, Long measureId) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND));
        if (!businessId.equals(measure.getNodeBusinessId())) {
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    "Measure does not belong to the business: measureId=" + measureId + ", businessId=" + businessId);
        }
    }
}
