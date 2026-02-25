package com.lge.winx.biz.syslog.application.port;

/**
 * My Approvals 엑셀 다운로드 시스템 로그 저장 UseCase.
 * 상세: "엑셀 다운로드". measureId 없이 businessId만 저장.
 */
public interface MyApprovalsExcelDownloadSystemLogUseCase {

    void save(Long nodeBusinessId);
}
