package com.lge.winx.biz.syslog.application.port;

/**
 * Mass Upload 메뉴 생성(업로드) 시스템 로그 저장 UseCase.
 * 액션: 생성, 상세: 업로드된 파일명. nodeBusinessId 필수. measureId 미사용.
 */
public interface MassUploadSystemLogUseCase {

    void save(Long nodeBusinessId, String uploadedFileName);
}
