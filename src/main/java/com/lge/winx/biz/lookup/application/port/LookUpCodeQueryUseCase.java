package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeResponse;
import java.util.List;

public interface LookUpCodeQueryUseCase {

    List<LookupCodeResponse> getMeasureType(String lang);

    List<LookupCodeResponse> getMeasureFrequency(String lang);

    List<LookupCodeResponse> getMeasureCustomized(String lang);

    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang);

    /** isActive null: 전체, true: 활성만, false: 비활성만. null이면 기존 getMeasureAccount(lang)와 동일(전체). */
    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Boolean isActive);
}
