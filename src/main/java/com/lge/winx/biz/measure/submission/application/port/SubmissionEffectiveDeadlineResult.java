package com.lge.winx.biz.measure.submission.application.port;

import java.time.LocalDateTime;

public record SubmissionEffectiveDeadlineResult(
        LocalDateTime deadlineAt,
        boolean mailReminderAvailable
) {
}
