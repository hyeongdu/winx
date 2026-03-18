package com.lge.winx.biz.measure.dashboard.application.port;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringMailReminderRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringMailReminderResponse;

public interface SubmissionMonitoringMailCommandUseCase {

    SubmissionMonitoringMailReminderResponse sendMailReminders(SubmissionMonitoringMailReminderRequest request);
}
