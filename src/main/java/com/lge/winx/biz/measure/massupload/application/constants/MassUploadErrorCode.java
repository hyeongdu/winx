package com.lge.winx.biz.measure.massupload.application.constants;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Mass Upload 검증 실패 시 에러 코드 (notApplied.errorCode 등).
 */
@Getter
@RequiredArgsConstructor
public enum MassUploadErrorCode {

    MEASURE_ID_DUPLICATE_IN_SHEET("MEASURE_ID_DUPLICATE_IN_SHEET", "Measure ID가 시트 내 중복됩니다.", "Measure ID를 고유하게 입력하거나 한 건만 남기세요."),
    MAPPING_CODE_DUPLICATE_IN_SHEET("MAPPING_CODE_DUPLICATE_IN_SHEET", "Mapping Code가 시트 내 중복됩니다.", "동일 Mapping Code는 첫 번째 행만 적용됩니다. 중복 행을 제거하거나 코드를 수정하세요."),
    TASK_TRACKING_ID_DUPLICATE_IN_SHEET("TASK_TRACKING_ID_DUPLICATE_IN_SHEET", "동일 Measure 내 Task trackingId가 중복됩니다.", "Task trackingId를 고유하게 입력하세요."),
    POTENTIAL_NO_REQUIRED("POTENTIAL_NO_REQUIRED", "Potential No가 비어 있습니다.", "No 값을 입력하세요."),
    POTENTIAL_NO_DUPLICATE_IN_SHEET("POTENTIAL_NO_DUPLICATE_IN_SHEET", "동일 Measure 내 Potential No가 중복됩니다.", "No를 고유하게 입력하세요."),
    POTENTIAL_YEAR_OUT_OF_MEASURE_PERIOD("POTENTIAL_YEAR_OUT_OF_MEASURE_PERIOD", "Potential 연도가 Measure 기간 밖입니다.", "Measure Start Year ~ End Year 범위 내 연도만 입력하세요."),
    MEASURE_ID_NOT_FOUND("MEASURE_ID_NOT_FOUND", "Measure ID를 찾을 수 없습니다.", "존재하는 Measure ID를 입력하거나 신규는 Mapping Code만 사용하세요."),
    MEASURE_ID_BUSINESS_MISMATCH("MEASURE_ID_BUSINESS_MISMATCH", "Measure ID가 해당 사업 소속이 아닙니다.", "해당 사업의 Measure ID를 입력하세요."),
    MAPPING_CODE_REQUIRED_FOR_NEW_ROW("MAPPING_CODE_REQUIRED_FOR_NEW_ROW", "신규 행에는 Mapping Code가 필수입니다.", "Mapping Code를 입력하세요."),
    MEASURE_NOT_RESOLVED("MEASURE_NOT_RESOLVED", "Measure ID/Mapping Code에 해당하는 Measure 행이 없습니다.", "Measure Upload 시트에 해당 키의 행을 추가하세요."),
    OH_ACCOUNT_INVALID("OH_ACCOUNT_INVALID", "OH Account 값이 lookup에 없거나 허용 목록이 아닙니다.", "OH Account는 account level 2 중 AC0052를 제외한 값만 사용 가능합니다. lookup 값을 확인하세요."),
    MODULE_NOT_FOUND("MODULE_NOT_FOUND", "입력한 Module 이름에 해당하는 모듈이 없습니다.", "해당 사업의 Module 이름을 확인하거나, 모듈을 먼저 등록하세요."),
    MODULE_STAFFING_INCOMPLETE("MODULE_STAFFING_INCOMPLETE", "해당 Module의 staffing이 모두 지정되지 않았습니다.", "Module의 PMO, Module Leader, Module Controller, Board Coach를 모두 지정하세요."),
    FILE_EMPTY_OR_INVALID("FILE_EMPTY_OR_INVALID", "파일이 비어 있거나 형식이 올바르지 않습니다.", "xlsx 파일을 확인하세요."),
    NO_DATA("NO_DATA", "1~3번 시트에 데이터 행이 없습니다.", "각 시트에 1행은 헤더, 2행부터 데이터를 넣으세요. (빈 시트/헤더만 있으면 이 오류 발생)"),
    SHEET_COUNT("SHEET_COUNT", "시트 수 부족.", "최소 3개 시트가 필요합니다. 1번=Measure, 2번=Task, 3번=Potential 순서로 두세요."),
    ;

    private final String code;
    private final String defaultMessage;
    private final String actionHint;
}
