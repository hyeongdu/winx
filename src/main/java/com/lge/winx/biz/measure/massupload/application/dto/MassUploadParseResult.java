package com.lge.winx.biz.measure.massupload.application.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 엑셀 파싱 결과: 3개 시트(Measure Upload, Task Upload, Potential Upload)별 데이터 행 목록.
 * <p>헤더 행은 제외하고 데이터 행만 담으며, rowNumber는 1-based.</p>
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MassUploadParseResult {

    /** Measure Upload 시트 데이터 행 (헤더 제외) */
    private List<MeasureUploadRowDto> measureRows;

    /** Task Upload 시트 데이터 행 */
    private List<TaskUploadRowDto> taskRows;

    /** Potential Upload 시트 데이터 행 */
    private List<PotentialUploadRowDto> potentialRows;

    /** 파싱 단계 에러 메시지 (파일/시트 오류 시). 비어 있으면 정상 파싱. */
    private List<String> parseErrors;

    /**
     * 3개 시트의 데이터 행 수 합계. (스펙 totalRows 계산용)
     *
     * @return measureRows + taskRows + potentialRows 크기 합
     */
    public int getTotalRows() {
        int m = measureRows != null ? measureRows.size() : 0;
        int t = taskRows != null ? taskRows.size() : 0;
        int p = potentialRows != null ? potentialRows.size() : 0;
        return m + t + p;
    }

    /**
     * 파싱 에러 존재 여부.
     *
     * @return parseErrors가 null이 아니고 비어 있지 않으면 true
     */
    public boolean hasParseErrors() {
        return parseErrors != null && !parseErrors.isEmpty();
    }
}
