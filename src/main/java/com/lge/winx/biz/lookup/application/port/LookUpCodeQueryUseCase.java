package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeResponse;
import java.util.List;

public interface LookUpCodeQueryUseCase {

    /**
     * Measure Type(과제유형) 코드 목록.
     * <p>lang 기준으로 한/영 이름을 내려주며, 마스터 기준 활성(is_active=true)만 반환.</p>
     */
    List<LookupCodeResponse> getMeasureType(String lang);

    /**
     * Measure Type(과제유형) 코드 목록.
     * <p>nodeBusinessId/isActive optional.</p>
     * <ul>
     *   <li>nodeBusinessId null &amp; isActive null: 마스터 전체(활성/비활성)</li>
     *   <li>nodeBusinessId null &amp; isActive true/false: 마스터 is_active 기준으로 활성/비활성 필터</li>
     *   <li>nodeBusinessId 존재: measure_type_business.is_active를 우선 사용, 없으면 마스터 is_active를 사용하는 Fallback 후 활성/비활성 필터</li>
     * </ul>
     */
    List<LookupCodeResponse> getMeasureType(String lang, Long nodeBusinessId, Boolean isActive);

    /**
     * Measure Frequency(빈도) 코드 목록.
     * <p>lang 기준으로 한/영 이름을 내려주며, 마스터 기준 활성(is_active=true)만 반환.</p>
     */
    List<LookupCodeResponse> getMeasureFrequency(String lang);

    /**
     * Measure Frequency(빈도) 코드 목록.
     * <p>nodeBusinessId/isActive optional.</p>
     * <ul>
     *   <li>nodeBusinessId null &amp; isActive null: 마스터 전체(활성/비활성)</li>
     *   <li>nodeBusinessId null &amp; isActive true/false: 마스터 is_active 기준으로 활성/비활성 필터</li>
     *   <li>nodeBusinessId 존재: measure_frequency_business.is_active를 우선 사용, 없으면 마스터 is_active를 사용하는 Fallback 후 활성/비활성 필터</li>
     * </ul>
     */
    List<LookupCodeResponse> getMeasureFrequency(String lang, Long nodeBusinessId, Boolean isActive);

    /**
     * Measure Customized(특화구분) 코드 목록.
     * <p>마스터 기준 활성(is_active=true)만 반환하며, 이름은 한글(name)만 사용.</p>
     */
    List<LookupCodeResponse> getMeasureCustomized(String lang);

    /**
     * Measure Customized(특화구분) 코드 목록.
     * <p>nodeBusinessId/isActive optional.</p>
     * <ul>
     *   <li>nodeBusinessId null &amp; isActive null: 마스터 전체(활성/비활성)</li>
     *   <li>nodeBusinessId null &amp; isActive true/false: 마스터 is_active 기준으로 활성/비활성 필터</li>
     *   <li>nodeBusinessId 존재: measure_customized_business.is_active를 우선 사용, 없으면 마스터 is_active를 사용하는 Fallback 후 활성/비활성 필터</li>
     * </ul>
     */
    List<LookupCodeResponse> getMeasureCustomized(String lang, Long nodeBusinessId, Boolean isActive);

    /**
     * 일반 Measure Account 계층.
     * <p>NOT_APPLICABLE(AC0001)은 트리에서 제외, 기타 KPI 코드는 포함.</p>
     */
    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang);

    /**
     * 일반 Measure Account 계층.
     * <p>isActive null: 전체, true: 활성만, false: 비활성만. null이면 기존 getMeasureAccount(lang)와 동일(전체).</p>
     * <p>NOT_APPLICABLE(AC0001)은 항상 제외, 기타 KPI 코드는 포함.</p>
     */
    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Boolean isActive);

    /**
     * 일반 Measure Account 계층.
     * <p>nodeBusinessId/isActive optional. Fallback 적용. isActive null=전체, true=활성만, false=비활성만.</p>
     * <p>NOT_APPLICABLE(AC0001)은 항상 제외, 기타 KPI 코드는 포함.</p>
     */
    List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Long nodeBusinessId, Boolean isActive);

    /**
     * OH(Overhead)용 Measure Account 계층.
     * <p>NOT_APPLICABLE(AC0001)은 포함, 기타 KPI(AC0000, AC0146)는 제외.</p>
     */
    List<LookupCodeTreeNodeResponse> getMeasureOhAccount(String lang);

    /**
     * OH(Overhead)용 Measure Account 계층.
     * <p>nodeBusinessId/isActive optional, Fallback 적용.</p>
     * <p>NOT_APPLICABLE(AC0001)은 포함, 기타 KPI(AC0000, AC0146)는 제외.</p>
     */
    List<LookupCodeTreeNodeResponse> getMeasureOhAccount(String lang, Long nodeBusinessId, Boolean isActive);

    /**
     * Measure Account 계층 (by-active 전용).
     * <p>NOT_APPLICABLE(AC0001) 및 기타 KPI(AC0000, AC0052 등)를 모두 제외한 트리. nodeBusinessId/isActive optional, Fallback 적용.</p>
     */
    List<LookupCodeTreeNodeResponse> getMeasureAccountExcludeSystemCodes(String lang, Long nodeBusinessId, Boolean isActive);
}
