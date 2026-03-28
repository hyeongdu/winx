package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringModuleSummaryResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionExcelResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringTotalStatusResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionPageResponse;
import org.springframework.data.domain.Pageable;

public interface SubmissionMonitoringQueryUseCase {

    SubmissionMonitoringModuleSummaryResponse getModuleSummary(Long businessId);

    SubmissionMonitoringSubmissionPageResponse getSubmissions(
            SubmissionMonitoringSubmissionRequest query,
            Pageable pageable,
            String lang);

    SubmissionMonitoringSubmissionExcelResponse getSubmissionsExcel(
            SubmissionMonitoringSubmissionRequest query,
            Pageable pageable,
            String lang);

    SubmissionMonitoringTotalStatusResponse getTotalSubmissionStatus(Long businessId);
}
