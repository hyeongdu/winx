package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineQueryUseCase;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineResult;
import com.lge.winx.biz.measure.submission.domain.DeadlineDateResolver;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubmissionEffectiveDeadlineQueryService implements SubmissionEffectiveDeadlineQueryUseCase {

    private final DeadlineSettingQueryPort deadlineSettingQueryPort;

    @Override
    public SubmissionEffectiveDeadlineResult getEffectiveDeadline(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        DeadlineSetting deadlineSetting = deadlineSettingQueryPort.findActiveByBusinessId(businessId)
                .orElse(null);
        LocalDateTime deadlineAt = DeadlineDateResolver.resolve(deadlineSetting);
        boolean mailReminderAvailable = AppClock.nowDateTime().isBefore(deadlineAt);
        return new SubmissionEffectiveDeadlineResult(deadlineAt, mailReminderAvailable);
    }
}
