package com.lge.winx.biz.syslog.application.port;

/**
 * 사업 카드 생성 시스템 로그 저장 UseCase.
 */
public interface BusinessCardCreateSystemLogUseCase {

    void save(Long nodeBusinessId, String nodeBusinessName);
}
