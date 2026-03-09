package com.lge.winx.biz.syslog.application.port;

/**
 * Measure List Drop 액션 시스템 로그 저장 UseCase.
 * 메뉴=Measure List(07), 상세=PMO Drop으로 system_log 1건 저장.
 */
public interface MeasureListDropSystemLogUseCase {

    void save(Long nodeMeasureId, Long nodeBusinessId);
}
