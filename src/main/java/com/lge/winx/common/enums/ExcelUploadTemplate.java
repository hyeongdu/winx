package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 업로드용 엑셀 템플릿의 클래스패스 위치와 다운로드 파일명을 한곳에서 관리합니다.
 */
@Getter
@RequiredArgsConstructor
public enum ExcelUploadTemplate {

    /** User Information 등록 양식 ({@code /v2/account-access/user-authorities/template}) */
    USER_INFORMATION("user_information_upload_template.xlsx"),

    /** Measure Task 업로드 양식 ({@code /v2/measure/node-measures/measure-task/template}) */
    MEASURE_TASK_UPLOAD("measure_task_upload_template.xlsx"),
    ;

    /** {@code src/main/resources/} 기준 상대 디렉터리 (끝에 {@code /} 포함) */
    public static final String CLASSPATH_DIRECTORY = "templates/excel/";

    public static final String XLSX_MEDIA_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private final String fileName;

    public String classpathPath() {
        return CLASSPATH_DIRECTORY + fileName;
    }
}
