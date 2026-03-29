package com.lge.winx.biz.measure.report.application.port;

import com.lge.winx.biz.measure.report.api.dto.ReportPivotResponse;
import com.lge.winx.biz.measure.report.api.dto.ReportPivotSaveRequest;
import java.util.List;

public interface ReportPivotUseCase {

    Long save(ReportPivotSaveRequest request);

    void update(Long id, ReportPivotSaveRequest request);

    List<ReportPivotResponse> getFavorites(Long nodeBusinessId);

    ReportPivotResponse getFavorite(Long id);

    void delete(Long id);

}
