package com.lge.winx.biz.measure.shared.application.port;

public interface MeasureAnnualForecastSnapshotExistsUseCase {

    boolean exists(Long businessId, Integer captureYear, Integer captureMonth);
}
