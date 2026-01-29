package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.LookupCodeDto;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeDto;
import com.lge.winx.biz.lookup.api.dto.MeasurePeriodItemDto;
import java.util.List;

public interface LookUpCodeUseCase {

    List<LookupCodeDto> getMeasureType(String lang);

    List<LookupCodeDto> getMeasureFrequency(String lang);

    List<LookupCodeDto> getMeasureCustomized(String lang);

    List<LookupCodeTreeNodeDto> getMeasureAccount(String lang);

    List<MeasurePeriodItemDto> getMeasurePeriod();
}
