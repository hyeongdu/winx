package com.lge.winx.biz.measure.nodemeasure.application.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureAssumptionAttachmentResponse;
import java.util.List;

public interface NodeMeasureAssumptionAttachmentQueryUseCase {

    List<NodeMeasureAssumptionAttachmentResponse> getAssumptionAttachments(Long measureId);
}
