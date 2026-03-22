package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;

/**
 * 기존 Measure 수정 시 시트 한 행에서 파싱한 값 + 대상 엔티티.
 */
public record MassUploadMeasureSheetUpdateContext(
        NodeMeasure measure,
        MeasureUploadRowDto row,
        String name,
        Integer startYear,
        Integer endYear,
        String measureTypeCode,
        String legalEntityCode,
        String departmentCode,
        Long measureOwnerId,
        String currencyCode
) {
}
