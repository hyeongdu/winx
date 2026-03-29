package com.lge.winx.biz.measure.report.application.port;

import com.lge.winx.biz.measure.report.api.dto.ReportPreviewRequest;
import com.lge.winx.biz.measure.report.api.dto.ReportPreviewResponse;

public interface ReportPreviewUseCase {

    ReportPreviewResponse getReportPreview(ReportPreviewRequest request);

}
