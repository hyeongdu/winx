package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.dto.SystemLogSaveCommand;

/**
 * 시스템 로그 1건 저장 UseCase.
 * 다른 도메인에서 호출 시 command에 log_detail을 채워 넘기거나, 상세 전용 UseCase를 통해 저장한다.
 */
public interface SaveSystemLogUseCase {

    void save(SystemLogSaveCommand command);
}
