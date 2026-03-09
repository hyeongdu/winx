package com.lge.winx.biz.syslog.application.port;

/**
 * Measure List 종료(Complete) 액션 시스템 로그 저장 UseCase.
 * 메뉴=Measure List(07), 상세=Measure 종료로 system_log 1건 저장.
 */
public interface MeasureListCompleteSystemLogUseCase {

    void save(Long nodeMeasureId, Long nodeBusinessId);
}
