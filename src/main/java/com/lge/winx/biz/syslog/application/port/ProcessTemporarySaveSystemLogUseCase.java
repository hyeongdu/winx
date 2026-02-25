package com.lge.winx.biz.syslog.application.port;

import com.lge.winx.biz.syslog.application.enums.process.ProcessTemporarySaveDetailCode;

/**
 * Process 임시저장 시스템 로그 저장 UseCase.
 * 한 번에 하나의 항목만 저장 가능.
 */
public interface ProcessTemporarySaveSystemLogUseCase {

    void save(ProcessTemporarySaveDetailCode detail, Long nodeBusinessId, Long nodeMeasureId);
}
