package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureTypeCreateCommand;

/** Measure Type 등록 UseCase. */
public interface MeasureTypeCreateUseCase {

    String create(MeasureTypeCreateCommand command);
}
