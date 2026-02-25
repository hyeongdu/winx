package com.lge.winx.biz.syslog.application.port;

/**
 * Submission Monitoring 메뉴 수정 시스템 로그 저장 UseCase.
 * 상세: "일괄 메일 발송: #n 건". nodeBusinessId 필수. measureId 미사용.
 */
public interface SubmissionMonitoringUpdateSystemLogUseCase {

    void save(Long nodeBusinessId, int sendMailCount);
}
