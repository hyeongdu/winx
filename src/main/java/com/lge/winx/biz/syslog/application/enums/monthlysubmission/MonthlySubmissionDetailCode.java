package com.lge.winx.biz.syslog.application.enums.monthlysubmission;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.Getter;

/**
 * Monthly Submission 제출 월 (1월 제출 ~ 12월 제출).
 * log_detail 상세 표시용. 영문은 Jan, Feb 등 3글자 약어 + Submission.
 * 월(1~12) 파라미터로 fromMonth(month) 조회.
 */
@Getter
public enum MonthlySubmissionDetailCode {

    MONTH_01("1월 제출", "Jan Submission"),
    MONTH_02("2월 제출", "Feb Submission"),
    MONTH_03("3월 제출", "Mar Submission"),
    MONTH_04("4월 제출", "Apr Submission"),
    MONTH_05("5월 제출", "May Submission"),
    MONTH_06("6월 제출", "Jun Submission"),
    MONTH_07("7월 제출", "Jul Submission"),
    MONTH_08("8월 제출", "Aug Submission"),
    MONTH_09("9월 제출", "Sep Submission"),
    MONTH_10("10월 제출", "Oct Submission"),
    MONTH_11("11월 제출", "Nov Submission"),
    MONTH_12("12월 제출", "Dec Submission"),
    ;

    private final String displayName;
    private final String displayNameEn;

    MonthlySubmissionDetailCode(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }

    public static MonthlySubmissionDetailCode fromMonth(int month) {
        if (month < 1 || month > 12) {
            throw new CustomApiException(BaseErrorCode.SYSLOG_INVALID_PARAM);
        }
        return values()[month - 1];
    }
}
