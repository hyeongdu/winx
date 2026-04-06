package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureAnnualForecastRepository;
import java.util.List;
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

    @Override
    public List<MeasureAnnualForecast> findAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
            Long businessId, String captureYear, String captureMonth, String targetYear) {
        return measureAnnualForecastRepository.findAllByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
                businessId, captureYear, captureMonth, targetYear);
    }
}
