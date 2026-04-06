package com.lge.winx.biz.measure.shared.persistence.port;

public interface MeasureAnnualForecastQueryPort {

    boolean existsByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
            Long businessId, String captureYear, String captureMonth, String targetYear);
}
