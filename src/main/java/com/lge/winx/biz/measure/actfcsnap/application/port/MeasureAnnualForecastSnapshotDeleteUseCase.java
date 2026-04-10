package com.lge.winx.biz.measure.actfcsnap.application.port;

public interface MeasureAnnualForecastSnapshotDeleteUseCase {

    void delete(Long businessId, Integer captureYear, Integer captureMonth);
}
