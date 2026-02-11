package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureCustomizedUpdateCommand;

/** Measure Customized 수정 UseCase. */
public interface MeasureCustomizedUpdateUseCase {

    String update(String code, MeasureCustomizedUpdateCommand command);
}
