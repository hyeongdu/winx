package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountUpdateCommand;

/** Measure Account 수정 UseCase. AC0000(기타 KPI)은 코드·sortOrder 수정 불가. */
public interface MeasureAccountUpdateUseCase {

    String update(String code, MeasureAccountUpdateCommand command);
}
