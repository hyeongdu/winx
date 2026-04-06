package com.lge.winx.biz.measure.shared.application;

import com.lge.winx.biz.measure.shared.application.port.MeasureAnnualForecastSnapshotExistsUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureAnnualForecastQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureAnnualForecastSnapshotExistsService implements MeasureAnnualForecastSnapshotExistsUseCase {

    private final MeasureAnnualForecastQueryPort measureAnnualForecastQueryPort;

    @Override
    public boolean exists(Long businessId, Integer captureYear, Integer captureMonth) {
        return measureAnnualForecastQueryPort.existsByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
                businessId,
                String.valueOf(captureYear),
                formatMonth(captureMonth),
                currentTargetYear());
    }

    private String currentTargetYear() {
        return String.valueOf(com.lge.winx.shared.AppClock.nowDateTime().getYear());
    }

    private String formatMonth(Integer month) {
        return String.format("%02d", month);
    }
}
