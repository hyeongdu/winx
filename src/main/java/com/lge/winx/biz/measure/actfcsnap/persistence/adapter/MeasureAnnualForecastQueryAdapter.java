package com.lge.winx.biz.measure.actfcsnap.persistence.adapter;

import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureAnnualForecastRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureAnnualForecastQueryAdapter implements MeasureAnnualForecastQueryPort {

    private final MeasureAnnualForecastRepository measureAnnualForecastRepository;

    @Override
    public boolean existsByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
            Long businessId, String captureYear, String captureMonth, String targetYear) {
        return measureAnnualForecastRepository.existsByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
                businessId, captureYear, captureMonth, targetYear);
    }
}
