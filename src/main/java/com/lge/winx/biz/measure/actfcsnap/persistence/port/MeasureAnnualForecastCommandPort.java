package com.lge.winx.biz.measure.actfcsnap.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import java.util.List;

public interface MeasureAnnualForecastCommandPort {

    void deleteAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
            Long businessId, String captureYear, String captureMonth, String targetYear);

    List<MeasureAnnualForecast> saveAll(List<MeasureAnnualForecast> entities);
}
