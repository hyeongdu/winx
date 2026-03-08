package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeResponse;
import java.util.List;

public interface LookUpCodeQueryUseCase {

    List<LookupCodeResponse> getMeasureType(String lang);

    /** nodeBusinessId/isActive optional. null이면 마스터 활성만. Fallback: 비즈니스 전용 → 마스터. */
    List<LookupCodeResponse> getMeasureType(String lang, Long nodeBusinessId, Boolean isActive);

    List<LookupCodeResponse> getMeasureFrequency(String lang);

    List<LookupCodeResponse> getMeasureFrequency(String lang, Long nodeBusinessId, Boolean isActive);

    List<LookupCodeResponse> getMeasureCustomized(String lang);

    List<LookupCodeResponse> getMeasureCustomized(String lang, Long nodeBusinessId, Boolean isActive);

    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang);

    /** isActive null: 전체, true: 활성만, false: 비활성만. null이면 기존 getMeasureAccount(lang)와 동일(전체). */
    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Boolean isActive);

    /** nodeBusinessId/isActive optional. Fallback 적용. isActive null=전체, true=활성만, false=비활성만. */
    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Long nodeBusinessId, Boolean isActive);
}
