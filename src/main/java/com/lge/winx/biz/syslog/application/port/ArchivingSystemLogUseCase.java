package com.lge.winx.biz.syslog.application.port;

/**
 * Archiving 메뉴 생성 시스템 로그 저장 UseCase.
 * 메뉴 타입 + 액션 타입(생성)으로 구분, 상세도 actionType name. nodeBusinessId 필수. measureId 미사용.
 */
public interface ArchivingSystemLogUseCase {

    void save(Long nodeBusinessId);
}
