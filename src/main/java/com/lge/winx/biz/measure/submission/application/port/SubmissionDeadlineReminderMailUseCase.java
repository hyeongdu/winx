package com.lge.winx.biz.measure.submission.application.port;

/**
 * 제출 마감 7일 전 도래 알림 메일 일배치 UseCase.
 * <p>
 * 매일 1회 스케줄에서 호출되며, 마감일이 오늘 기준 7일 뒤인 사업에 대해
 * IL2/IL3/IL4 + measure_status=START 과제가 1개라도 있는 measure_owner에게
 * 사업당 owner당 1통씩 안내 메일을 발송한다.
 * </p>
 */
public interface SubmissionDeadlineReminderMailUseCase {

    void execute();
}
