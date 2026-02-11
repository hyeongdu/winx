package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureFrequencyUpdateCommand;

/** Measure Frequency 수정 UseCase. */
public interface MeasureFrequencyUpdateUseCase {

    String update(String code, MeasureFrequencyUpdateCommand command);
}
