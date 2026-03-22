package com.lge.winx.biz.measure.massupload.application.apply;

import java.time.LocalDate;

/**
 * Mass Upload Task 시트 1행에서 파싱한 저장 입력. 기존 실행 Task API DTO와 분리한다.
 */
public record MassUploadTaskSheetParsedRow(
        Integer trackingId,
        String action,
        String remarks,
        String taskStatusCode,
        LocalDate planStart,
        LocalDate planEnd,
        LocalDate implementationStart,
        LocalDate implementationEnd
) {
}
