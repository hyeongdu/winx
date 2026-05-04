package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureAssumptionAttachmentResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureAssumptionAttachmentQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeMeasureAssumptionAttachmentQueryService implements NodeMeasureAssumptionAttachmentQueryUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final AttachmentQueryUseCase attachmentQueryUseCase;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public List<NodeMeasureAssumptionAttachmentResponse> getAssumptionAttachments(Long measureId) {
        if (measureId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        NodeMeasure measure = nodeMeasureQueryPort
                .findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());

        List<AttachmentMetadataDto> attachments = attachmentQueryUseCase.findAllActive(
                AttachmentTypeCode.ASSUMPTION_OF_MEASURE.getCode(),
                measureId);

        return attachments.stream()
                .map(attachment -> new NodeMeasureAssumptionAttachmentResponse(
                        attachment.id(),
                        attachment.originalFilename(),
                        buildDownloadUrl(measureId, attachment.id())))
                .toList();
    }

    private String buildDownloadUrl(Long measureId, Long attachmentId) {
        return "/v2/measure/node-measures/" + measureId + "/attachments/assumptions/" + attachmentId;
    }
}
