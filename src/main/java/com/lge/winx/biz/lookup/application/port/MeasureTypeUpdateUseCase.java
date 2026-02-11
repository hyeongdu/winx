package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureTypeUpdateCommand;

/** Measure Type 수정 UseCase. */
public interface MeasureTypeUpdateUseCase {

    String update(String code, MeasureTypeUpdateCommand command);
}
