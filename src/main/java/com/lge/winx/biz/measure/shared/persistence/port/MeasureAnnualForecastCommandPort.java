package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import java.util.List;

public interface MeasureAnnualForecastCommandPort {

    List<MeasureAnnualForecast> saveAll(List<MeasureAnnualForecast> entities);
}
