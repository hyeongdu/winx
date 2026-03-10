package com.lge.winx.biz.measure.massupload.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/**
 * Measure Upload 시트의 데이터 1행 (파싱 결과).
 * <p>rowNumber는 엑셀 행 기준 1-based(헤더가 1행이면 데이터는 2행부터). cells는 첫 행 헤더 컬럼명 → 셀 값.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MeasureUploadRowDto {

    /** 엑셀 행 번호 (1-based, 헤더 제외한 데이터 행 순서) */
    private int rowNumber;

    /** 컬럼명(헤더) → 셀 값 문자열. 파서가 시트 1행을 키로 매핑. */
    private Map<String, String> cells;
}
