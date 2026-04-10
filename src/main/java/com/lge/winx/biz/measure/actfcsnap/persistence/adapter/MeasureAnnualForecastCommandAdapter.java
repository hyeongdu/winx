package com.lge.winx.biz.measure.actfcsnap.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import com.lge.winx.biz.measure.actfcsnap.persistence.port.MeasureAnnualForecastCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureAnnualForecastRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureAnnualForecastCommandAdapter implements MeasureAnnualForecastCommandPort {

    private final MeasureAnnualForecastRepository measureAnnualForecastRepository;

    @Override
    public int deleteAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
            Long businessId, String captureYear, String captureMonth, String targetYear) {
        return measureAnnualForecastRepository
                .deleteAllByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
                        businessId, captureYear, captureMonth, targetYear);
    }

    @Override
    public List<MeasureAnnualForecast> saveAll(List<MeasureAnnualForecast> entities) {
        return measureAnnualForecastRepository.saveAll(entities);
    }
}
