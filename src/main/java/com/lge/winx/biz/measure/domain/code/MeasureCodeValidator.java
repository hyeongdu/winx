package com.lge.winx.biz.measure.domain.code;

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

import java.util.List;

/**
 * Measure 도메인에서 사용하는 "코드값" 유효성 검증기.
 *
 * <p>용도:</p>
 * <ul>
 *   <li>입력이 이미 코드 형태일 때(예: {@code MT01}, {@code F001}, {@code LEGAL01} 등)
 *       해당 코드가 현재 도메인 기준으로 유효한지(존재 여부 중심)를 검증한다.</li>
 *   <li>Mass Upload에서 이름(name/name_en) → code 변환은
 *       {@link com.lge.winx.biz.measure.massupload.application.code.MassUploadInputCodeResolver}가 담당하고,
 *       이 클래스는 <b>변환 이후의 코드값</b>에 대한 검증만 담당한다.</li>
 *   <li>Mass Upload 외에도 Form/API/배치 등에서 공통으로 사용할 수 있는 도메인 레벨 Validator.</li>
 * </ul>
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureCodeValidator {

    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final ComCodeQueryPort comCodeQueryPort;

    /**
     * Measure Type 코드 유효성.
     * <p>코드가 null/blank가 아니고, lookup 테이블(measure_type)에 존재하면 true.</p>
     */
    public boolean isValidMeasureTypeCode(String code) {
        if (isBlank(code)) {
            return false;
        }
        return lookUpCodeQueryPort.findMeasureTypeByCode(code.trim()).isPresent();
    }

    /**
     * Frequency 코드 유효성.
     * <p>코드가 null/blank가 아니고, lookup 테이블(measure_frequency)에 존재하면 true.</p>
     */
    public boolean isValidFrequencyCode(String code) {
        if (isBlank(code)) {
            return false;
        }
        return lookUpCodeQueryPort.findMeasureFrequencyByCode(code.trim()).isPresent();
    }

    /**
     * Customized 코드 유효성.
     * <p>코드가 null/blank가 아니고, lookup 테이블(measure_customized)에 존재하면 true.</p>
     */
    public boolean isValidCustomizedCode(String code) {
        if (isBlank(code)) {
            return false;
        }
        return lookUpCodeQueryPort.findMeasureCustomizedByCode(code.trim()).isPresent();
    }

    /**
     * Legal Entity 코드 유효성.
     * <p>코드가 null/blank가 아니고, common 영역의 legal_entity 테이블에 존재하면 true.</p>
     */
    public boolean isValidLegalEntityCode(String code) {
        if (isBlank(code)) {
            return false;
        }
        List<LegalEntity> list = comCodeQueryPort.findLegalEntitiesByCodes(List.of(code.trim()));
        return !list.isEmpty();
    }

    /**
     * Cost Center 코드 유효성.
     * <p>코드가 null/blank가 아니고, common 영역의 cost_center 테이블에 존재하면 true.</p>
     */
    public boolean isValidCostCenterCode(String code) {
        if (isBlank(code)) {
            return false;
        }
        List<CostCenter> list = comCodeQueryPort.findCostCentersByCodes(List.of(code.trim()));
        return !list.isEmpty();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}

