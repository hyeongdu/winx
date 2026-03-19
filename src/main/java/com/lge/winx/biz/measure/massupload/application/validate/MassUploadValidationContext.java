package com.lge.winx.biz.measure.massupload.application.validate;

import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;

import java.util.LinkedHashMap;
import java.util.Map;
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
    /** Cost Center/Department 입력값(name/name_en) → cost_center.code */
    final Map<String, String> costCenterNameToCode;
    /** Legal Entity 입력값(name/name_en) → legal_entity.code */
    final Map<String, String> legalEntityNameToCode;
    /** Measure Type 입력값(name/name_en) → measure_type.code */
    final Map<String, String> measureTypeNameToCode;
    /** Frequency 입력값(name/name_en) → measure_frequency.code */
    final Map<String, String> frequencyNameToCode;
    /** Customized 입력값(name) → measure_customized.code */
    final Map<String, String> customizedNameToCode;

    // ----- Sheet-only validation outputs -----
    final Set<String> duplicateMeasureIds;
    final Set<String> taskDuplicateKeyRows;
    final Set<String> potentialAccount2DuplicateKeyRows;
    final Set<String> potentialYearOutKeyRows;

    // key(Measure ID 또는 mappingCode) → Measure 시트 Currency
    final Map<String, String> keyToMeasureCurrency;
    // key → Potential 시트 Currency 집합
    final Map<String, Set<String>> keyToPotentialCurrencies;
    // key → Measure 기간(startYear,endYear)
    final Map<String, int[]> keyToYearRange;

    private MassUploadValidationContext(Builder b) {
        this.ohAccountValidCodes = b.ohAccountValidCodes;
        this.ohAccountNameEnToCode = b.ohAccountNameEnToCode;
        this.moduleByName = b.moduleByName;
        this.accountByNameEn = b.accountByNameEn;
        this.costCenterNameToCode = b.costCenterNameToCode;
        this.legalEntityNameToCode = b.legalEntityNameToCode;
        this.measureTypeNameToCode = b.measureTypeNameToCode;
        this.frequencyNameToCode = b.frequencyNameToCode;
        this.customizedNameToCode = b.customizedNameToCode;

        this.duplicateMeasureIds = b.duplicateMeasureIds;
        this.taskDuplicateKeyRows = b.taskDuplicateKeyRows;
        this.potentialAccount2DuplicateKeyRows = b.potentialAccount2DuplicateKeyRows;
        this.potentialYearOutKeyRows = b.potentialYearOutKeyRows;

        this.keyToMeasureCurrency = b.keyToMeasureCurrency;
        this.keyToPotentialCurrencies = b.keyToPotentialCurrencies;
        this.keyToYearRange = b.keyToYearRange;
    }

    static Builder builder() {
        return new Builder();
    }

    static final class Builder {
        Set<String> ohAccountValidCodes = Set.of();
        Map<String, String> ohAccountNameEnToCode = Map.of();
        Map<String, NodeModule> moduleByName = Map.of();
        Map<String, MeasureAccount> accountByNameEn = Map.of();
        Map<String, String> costCenterNameToCode = Map.of();
        Map<String, String> legalEntityNameToCode = Map.of();
        Map<String, String> measureTypeNameToCode = Map.of();
        Map<String, String> frequencyNameToCode = Map.of();
        Map<String, String> customizedNameToCode = Map.of();

        Set<String> duplicateMeasureIds = Set.of();
        Set<String> taskDuplicateKeyRows = Set.of();
        Set<String> potentialAccount2DuplicateKeyRows = Set.of();
        Set<String> potentialYearOutKeyRows = Set.of();

        Map<String, String> keyToMeasureCurrency = new LinkedHashMap<>();
        Map<String, Set<String>> keyToPotentialCurrencies = new LinkedHashMap<>();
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

        Builder costCenterNameToCode(Map<String, String> v) {
            this.costCenterNameToCode = v != null ? v : Map.of();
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

        Builder keyToYearRange(Map<String, int[]> v) {
            this.keyToYearRange = v != null ? v : new LinkedHashMap<>();
            return this;
        }

        MassUploadValidationContext build() {
            return new MassUploadValidationContext(this);
        }
    }
}

