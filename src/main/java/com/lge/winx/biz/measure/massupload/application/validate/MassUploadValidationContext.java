package com.lge.winx.biz.measure.massupload.application.validate;

import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.HashMap;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Validation 전 과정에서 공유되는 컨텍스트.
 * <p>
 * - 공통 lookup 캐시(OH Account / Module / Account2 lookup)
 * - 시트 내부 검증 결과(중복/기간/통화 등)
 * </p>
 */
final class MassUploadValidationContext {

    // ----- Lookup caches -----
    final Set<String> ohAccountValidCodes;
    final Map<String, String> ohAccountNameEnToCode;
    final Map<String, NodeModule> moduleByName;
    final Map<String, MeasureAccount> accountByNameEn;
    /** Department 입력값(name/name_en) → department.code */
    final Map<String, String> departmentNameToCode;
    /** Legal Entity 입력값(name/name_en) → legal_entity.code */
    final Map<String, String> legalEntityNameToCode;
    /** Measure Type 입력값(name/name_en) → measure_type.code */
    final Map<String, String> measureTypeNameToCode;
    /** Frequency 입력값(name/name_en) → measure_frequency.code */
    final Map<String, String> frequencyNameToCode;
    /** Customized 입력값(name) → measure_customized.code */
    final Map<String, String> customizedNameToCode;

    /** 동일 사업 내 tracking_id → Measure (검증 전 1회 배치 로드, N+1 방지) */
    final Map<String, NodeMeasure> measuresByTrackingId;

    /** Module이름|Workstream이름|Project이름|Initiative이름 → Initiative ID (신규 Measure name 중복 검증용) */
    final Map<String, Long> initiativePathToId;

    // ----- Sheet-only validation outputs -----
    final Set<String> duplicateMeasureIds;
    final Set<String> taskDuplicateKeyRows;
    final Set<String> potentialAccount2DuplicateKeyRows;
    final Set<String> potentialYearOutKeyRows;

    // key(Measure ID 또는 mappingCode) → Measure 시트 Currency (레거시·참고용)
    final Map<String, String> keyToMeasureCurrency;
    // key → Potential 시트 Currency 원문 집합 (레거시·참고용)
    final Map<String, Set<String>> keyToPotentialCurrencies;
    /** key → Potential 시트에서 정규화된 단일 통화 코드 (시트 단독 검증 통과 시만 존재) */
    final Map<String, String> keyToUnifiedPotentialCurrency;
    // key → Measure 기간(startYear,endYear)
    final Map<String, int[]> keyToYearRange;

    private MassUploadValidationContext(Builder b) {
        this.ohAccountValidCodes = b.ohAccountValidCodes;
        this.ohAccountNameEnToCode = b.ohAccountNameEnToCode;
        this.moduleByName = b.moduleByName;
        this.accountByNameEn = b.accountByNameEn;
        this.departmentNameToCode = b.departmentNameToCode;
        this.legalEntityNameToCode = b.legalEntityNameToCode;
        this.measureTypeNameToCode = b.measureTypeNameToCode;
        this.frequencyNameToCode = b.frequencyNameToCode;
        this.customizedNameToCode = b.customizedNameToCode;
        this.measuresByTrackingId = b.measuresByTrackingId;
        this.initiativePathToId = b.initiativePathToId;

        this.duplicateMeasureIds = b.duplicateMeasureIds;
        this.taskDuplicateKeyRows = b.taskDuplicateKeyRows;
        this.potentialAccount2DuplicateKeyRows = b.potentialAccount2DuplicateKeyRows;
        this.potentialYearOutKeyRows = b.potentialYearOutKeyRows;

        this.keyToMeasureCurrency = b.keyToMeasureCurrency;
        this.keyToPotentialCurrencies = b.keyToPotentialCurrencies;
        this.keyToUnifiedPotentialCurrency = b.keyToUnifiedPotentialCurrency;
        this.keyToYearRange = b.keyToYearRange;
    }

    /** tracking_id(트림) 기준으로 배치 맵에서 Measure 조회 */
    Optional<NodeMeasure> findMeasureByTrackingId(String trackingId) {
        if (trackingId == null || trackingId.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(measuresByTrackingId.get(trackingId.trim()));
    }

    static Builder builder() {
        return new Builder();
    }

    static final class Builder {
        Set<String> ohAccountValidCodes = Set.of();
        Map<String, String> ohAccountNameEnToCode = Map.of();
        Map<String, NodeModule> moduleByName = Map.of();
        Map<String, MeasureAccount> accountByNameEn = Map.of();
        Map<String, String> departmentNameToCode = Map.of();
        Map<String, String> legalEntityNameToCode = Map.of();
        Map<String, String> measureTypeNameToCode = Map.of();
        Map<String, String> frequencyNameToCode = Map.of();
        Map<String, String> customizedNameToCode = Map.of();
        Map<String, NodeMeasure> measuresByTrackingId = Map.of();
        Map<String, Long> initiativePathToId = new HashMap<>();

        Set<String> duplicateMeasureIds = Set.of();
        Set<String> taskDuplicateKeyRows = Set.of();
        Set<String> potentialAccount2DuplicateKeyRows = Set.of();
        Set<String> potentialYearOutKeyRows = Set.of();

        Map<String, String> keyToMeasureCurrency = new LinkedHashMap<>();
        Map<String, Set<String>> keyToPotentialCurrencies = new LinkedHashMap<>();
        Map<String, String> keyToUnifiedPotentialCurrency = new LinkedHashMap<>();
        Map<String, int[]> keyToYearRange = new LinkedHashMap<>();

        Builder ohAccountValidCodes(Set<String> v) {
            this.ohAccountValidCodes = v != null ? v : Set.of();
            return this;
        }

        Builder ohAccountNameEnToCode(Map<String, String> v) {
            this.ohAccountNameEnToCode = v != null ? v : Map.of();
            return this;
        }

        Builder moduleByName(Map<String, NodeModule> v) {
            this.moduleByName = v != null ? v : Map.of();
            return this;
        }

        Builder accountByNameEn(Map<String, MeasureAccount> v) {
            this.accountByNameEn = v != null ? v : Map.of();
            return this;
        }

        Builder departmentNameToCode(Map<String, String> v) {
            this.departmentNameToCode = v != null ? v : Map.of();
            return this;
        }

        Builder legalEntityNameToCode(Map<String, String> v) {
            this.legalEntityNameToCode = v != null ? v : Map.of();
            return this;
        }

        Builder measureTypeNameToCode(Map<String, String> v) {
            this.measureTypeNameToCode = v != null ? v : Map.of();
            return this;
        }

        Builder frequencyNameToCode(Map<String, String> v) {
            this.frequencyNameToCode = v != null ? v : Map.of();
            return this;
        }

        Builder customizedNameToCode(Map<String, String> v) {
            this.customizedNameToCode = v != null ? v : Map.of();
            return this;
        }

        Builder measuresByTrackingId(Map<String, NodeMeasure> v) {
            this.measuresByTrackingId = v != null ? v : Map.of();
            return this;
        }

        Builder initiativePathToId(Map<String, Long> v) {
            this.initiativePathToId = v != null ? v : new HashMap<>();
            return this;
        }

        Builder duplicateMeasureIds(Set<String> v) {
            this.duplicateMeasureIds = v != null ? v : Set.of();
            return this;
        }

        Builder taskDuplicateKeyRows(Set<String> v) {
            this.taskDuplicateKeyRows = v != null ? v : Set.of();
            return this;
        }

        Builder potentialAccount2DuplicateKeyRows(Set<String> v) {
            this.potentialAccount2DuplicateKeyRows = v != null ? v : Set.of();
            return this;
        }

        Builder potentialYearOutKeyRows(Set<String> v) {
            this.potentialYearOutKeyRows = v != null ? v : Set.of();
            return this;
        }

        Builder keyToMeasureCurrency(Map<String, String> v) {
            this.keyToMeasureCurrency = v != null ? v : new LinkedHashMap<>();
            return this;
        }

        Builder keyToPotentialCurrencies(Map<String, Set<String>> v) {
            this.keyToPotentialCurrencies = v != null ? v : new LinkedHashMap<>();
            return this;
        }

        Builder keyToUnifiedPotentialCurrency(Map<String, String> v) {
            this.keyToUnifiedPotentialCurrency = v != null ? v : new LinkedHashMap<>();
            return this;
        }

        Builder keyToYearRange(Map<String, int[]> v) {
            this.keyToYearRange = v != null ? v : new LinkedHashMap<>();
            return this;
        }

        MassUploadValidationContext build() {
            return new MassUploadValidationContext(this);
        }
    }
}

