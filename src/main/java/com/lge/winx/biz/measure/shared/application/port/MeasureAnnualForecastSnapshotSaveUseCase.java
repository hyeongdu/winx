package com.lge.winx.biz.measure.shared.application.port;

public interface MeasureAnnualForecastSnapshotSaveUseCase {

    long save(Long businessId, Integer captureYear, Integer captureMonth);
}
