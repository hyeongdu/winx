package com.lge.winx.biz.measure.dashboard.api.dto;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Locale;

public enum TargetViewPeriodType {
    MONTH,
    QUARTER;

    public static TargetViewPeriodType from(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "periodType is required. (MONTH|QUARTER)");
        }
        try {
            return TargetViewPeriodType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Invalid periodType. (MONTH|QUARTER)");
        }
    }
}

