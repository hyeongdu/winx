package com.lge.winx.biz.measure.actfcsnap.application.port;

public interface MeasureAnnualForecastSnapshotExistsUseCase {

    boolean exists(Long businessId, Integer captureYear, Integer captureMonth);
}
