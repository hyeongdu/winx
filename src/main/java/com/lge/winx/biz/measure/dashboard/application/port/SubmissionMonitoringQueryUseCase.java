package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringModuleSummaryResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionExcelResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringTotalStatusResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionPageResponse;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface SubmissionMonitoringQueryUseCase {

    SubmissionMonitoringModuleSummaryResponse getModuleSummary(Long businessId);

    SubmissionMonitoringSubmissionPageResponse getSubmissions(
            SubmissionMonitoringSubmissionRequest query,
            Pageable pageable,
            String lang);

    /**
     * @PreAuthorize 없이 내부 서버 간 호출용으로 제공되는 메서드.
     * Archiving 등 이미 인가된 컨텍스트에서만 사용한다.
     */
    List<SubmissionMonitoringSubmissionPageResponse.Item> getSubmissionsInternal(Long businessId, String lang);

    SubmissionMonitoringSubmissionExcelResponse getSubmissionsExcel(
            SubmissionMonitoringSubmissionRequest query,
            Pageable pageable,
            String lang);

    SubmissionMonitoringTotalStatusResponse getTotalSubmissionStatus(Long businessId);
}
