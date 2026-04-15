package com.lge.winx.biz.measure.dashboard.api.dto;

import java.util.Arrays;
import java.util.Locale;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SubmissionStatus {
    SUBMITTED("제출 완료", "Submitted", 1, "00"),
    NOT_SUBMITTED("미제출", "Not Submitted", 2, "01");

    private final String labelKo;
    private final String labelEn;
    private final int rank;
    private final String code;

    public String getLabel(String lang) {
        return "en".equalsIgnoreCase(lang) ? labelEn : labelKo;
    }

    public static SubmissionStatus from(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return Arrays.stream(values())
                .filter(v -> v.name().equals(raw.trim().toUpperCase(Locale.ROOT)))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown submission status: " + raw));
    }
}
