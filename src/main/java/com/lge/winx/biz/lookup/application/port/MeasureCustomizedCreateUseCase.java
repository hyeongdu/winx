package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureCustomizedCreateCommand;

/** Measure Customized 등록 UseCase. */
public interface MeasureCustomizedCreateUseCase {

    String create(MeasureCustomizedCreateCommand command);
}
