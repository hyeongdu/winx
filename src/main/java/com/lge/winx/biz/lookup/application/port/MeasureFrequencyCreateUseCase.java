package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureFrequencyCreateCommand;

/** Measure Frequency 등록 UseCase. */
public interface MeasureFrequencyCreateUseCase {

    String create(MeasureFrequencyCreateCommand command);
}
