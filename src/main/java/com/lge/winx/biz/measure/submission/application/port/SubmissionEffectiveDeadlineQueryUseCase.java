package com.lge.winx.biz.measure.submission.application.port;

public interface SubmissionEffectiveDeadlineQueryUseCase {

    SubmissionEffectiveDeadlineResult getEffectiveDeadline(Long businessId);
}
