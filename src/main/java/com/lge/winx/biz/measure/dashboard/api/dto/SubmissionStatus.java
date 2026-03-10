package com.lge.winx.biz.measure.dashboard.api.dto;

import java.util.Arrays;
import java.util.Locale;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SubmissionStatus {
    SUBMITTED("제출 완료", 1),
    PENDING("제출 대기", 2),
    NOT_SUBMITTED("미제출", 3);

    private final String label;
    private final int rank;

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
