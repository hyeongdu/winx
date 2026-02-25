package com.lge.winx.biz.syslog.application.port;

/**
 * Monthly Submission 제출 시스템 로그 저장 UseCase.
 * month: 1~12
 */
public interface MonthlySubmissionSystemLogUseCase {

    void save(int month, Long nodeBusinessId, Long nodeMeasureId);
}
