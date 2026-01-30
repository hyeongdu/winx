package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeResponse;
import com.lge.winx.biz.lookup.api.dto.MeasurePeriodItemResponse;
import java.util.List;

public interface LookUpCodeQueryUseCase {

    List<LookupCodeResponse> getMeasureType(String lang);

    List<LookupCodeResponse> getMeasureFrequency(String lang);

    List<LookupCodeResponse> getMeasureCustomized(String lang);

    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang);

    List<MeasurePeriodItemResponse> getMeasurePeriod();
}
