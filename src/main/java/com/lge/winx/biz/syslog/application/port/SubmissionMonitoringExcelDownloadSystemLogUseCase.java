package com.lge.winx.biz.syslog.application.port;

/**
 * Submission Monitoring 메뉴 엑셀다운로드 시스템 로그 저장 UseCase.
 * 상세: "엑셀다운로드". nodeBusinessId 필수. measureId 미사용.
 */
public interface SubmissionMonitoringExcelDownloadSystemLogUseCase {

    void save(Long nodeBusinessId);
}
