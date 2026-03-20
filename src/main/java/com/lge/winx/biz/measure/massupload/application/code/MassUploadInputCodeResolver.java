package com.lge.winx.biz.measure.massupload.application.code;

import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.common.persistence.entity.CostCenter;
import com.lge.winx.common.persistence.entity.LegalEntity;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Mass Upload 엑셀의 표시명(name/name_en 등)을 measure 관련 DB 코드로 해석한다.
 * <p>검증 단계에서 이름 → code lookup 맵으로 사용한다.</p>
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MassUploadInputCodeResolver {

    private final ComCodeQueryPort comCodeQueryPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    /** Cost Center/Department 입력값(name/name_en) → cost_center.code */
    public Map<String, String> getCostCenterNameToCodeMap() {
        Map<String, String> map = new LinkedHashMap<>();
        for (CostCenter e : comCodeQueryPort.findActiveCostCenters()) {
            putIfPresent(map, e.getName(), e.getCode());
            putIfPresent(map, e.getNameEn(), e.getCode());
        }
        return map;
    }

    /** Legal Entity 입력값(name/name_en) → legal_entity.code */
    public Map<String, String> getLegalEntityNameToCodeMap() {
        Map<String, String> map = new LinkedHashMap<>();
        for (LegalEntity e : comCodeQueryPort.findActiveLegalEntities()) {
            putIfPresent(map, e.getName(), e.getCode());
            putIfPresent(map, e.getNameEn(), e.getCode());
        }
        return map;
    }

    /** Measure Type 입력값(name/name_en) → measure_type.code (사업별 fallback 포함) */
    public Map<String, String> getMeasureTypeNameToCodeMap(Long nodeBusinessId) {
        List<MeasureType> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureType(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureType();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureType e : list) {
            putIfPresent(map, e.getName(), e.getCode());
            putIfPresent(map, e.getNameEn(), e.getCode());
        }
        return map;
    }

    /** Frequency 입력값(name/name_en) → measure_frequency.code (사업별 fallback 포함) */
    public Map<String, String> getFrequencyNameToCodeMap(Long nodeBusinessId) {
        List<MeasureFrequency> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureFrequency(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureFrequency();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureFrequency e : list) {
            putIfPresent(map, e.getName(), e.getCode());
            putIfPresent(map, e.getNameEn(), e.getCode());
        }
        return map;
    }

    /** Customized 입력값(name) → measure_customized.code (사업별 fallback 포함) */
    public Map<String, String> getCustomizedNameToCodeMap(Long nodeBusinessId) {
        List<MeasureCustomized> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureCustomized(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureCustomized();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureCustomized e : list) {
            putIfPresent(map, e.getName(), e.getCode());
        }
        return map;
    }

    private static void putIfPresent(Map<String, String> map, String rawName, String code) {
        if (map == null || rawName == null || rawName.isBlank() || code == null || code.isBlank()) {
            return;
        }
        map.put(rawName.trim().toLowerCase(), code);
    }
}
