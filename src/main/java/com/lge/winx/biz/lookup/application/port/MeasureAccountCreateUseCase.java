package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountCreateCommand;

/** Measure Account 등록 UseCase. */
public interface MeasureAccountCreateUseCase {

    String create(MeasureAccountCreateCommand command);
}
