package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface LookUpCodeQueryPort {

    List<MeasureType> getActiveMeasureType();

    /** nodeBusinessId null: 마스터 is_active만 사용. non-null: measure_type_business 있으면 그 값, 없으면 마스터 is_active (Fallback). */
    List<MeasureType> getActiveMeasureType(Long nodeBusinessId);

    /** isActive null/true: 활성만, false: 비활성만. nodeBusinessId null이면 마스터만, non-null이면 Fallback 적용. */
    List<MeasureType> getMeasureTypeByEffectiveActive(Long nodeBusinessId, Boolean isActive);

    List<MeasureFrequency> getActiveMeasureFrequency();

    /** nodeBusinessId null: 마스터만. non-null: Fallback(비즈니스 → 마스터). */
    List<MeasureFrequency> getActiveMeasureFrequency(Long nodeBusinessId);

    /** isActive null/true: 활성만, false: 비활성만. nodeBusinessId null이면 마스터만, non-null이면 Fallback 적용. */
    List<MeasureFrequency> getMeasureFrequencyByEffectiveActive(Long nodeBusinessId, Boolean isActive);

    List<MeasureCustomized> getActiveMeasureCustomized();

    /** nodeBusinessId null: 마스터만. non-null: Fallback(비즈니스 → 마스터). */
    List<MeasureCustomized> getActiveMeasureCustomized(Long nodeBusinessId);

    /** isActive null/true: 활성만, false: 비활성만. nodeBusinessId null이면 마스터만, non-null이면 Fallback 적용. */
    List<MeasureCustomized> getMeasureCustomizedByEffectiveActive(Long nodeBusinessId, Boolean isActive);

    List<MeasureAccount> getActiveMeasureAccount();

    /** nodeBusinessId null: 마스터만. non-null: Fallback(비즈니스 → 마스터). */
    List<MeasureAccount> getActiveMeasureAccount(Long nodeBusinessId);

    /** isActive null: 전체, true: 활성만, false: 비활성만. sortOrder 오름차순. */
    List<MeasureAccount> getMeasureAccountByIsActive(Boolean isActive);

    /** nodeBusinessId null: getMeasureAccountByIsActive(isActive)와 동일. non-null: Fallback 적용 후 isActive 필터. */
    List<MeasureAccount> getMeasureAccountByIsActive(Boolean isActive, Long nodeBusinessId);

    Optional<MeasureType> findMeasureTypeByCode(String code);

    /** name_en으로 Measure Type 1건 조회 (Mass Upload 영문 → code 매칭). */
    Optional<MeasureType> findMeasureTypeByNameEn(String nameEn);

    Optional<MeasureFrequency> findMeasureFrequencyByCode(String code);

    /** name_en으로 Measure Frequency 1건 조회 (Mass Upload 영문 → code 매칭). */
    Optional<MeasureFrequency> findMeasureFrequencyByNameEn(String nameEn);

    Optional<MeasureCustomized> findMeasureCustomizedByCode(String code);

    Optional<MeasureAccount> findMeasureAccountByCode(String code);

    /** name_en으로 계정 1건 조회 (Mass Upload Account2 → account_code 매칭). */
    Optional<MeasureAccount> findMeasureAccountByNameEn(String nameEn);

    /** 코드 목록으로 MeasureAccount를 bulk 조회. isActive 무관하게 조회. */
    Map<String, MeasureAccount> findMeasureAccountsByCodes(Set<String> codes);
}
