package com.lge.winx.biz.syslog.application.port;

/**
 * 시스템 로그 정리 UseCase.
 * 오늘 기준 90일 이전 reg_dtm 로그를 삭제한다.
 */
public interface SystemLogCleanupUseCase {

    void execute();
}

