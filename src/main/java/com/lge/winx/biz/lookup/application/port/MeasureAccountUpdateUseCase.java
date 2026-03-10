package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountUpdateCommand;

/**
 * Measure Account 수정 UseCase.
 * <p>AC0001(Not Applicable) 및 그 자식, AC0000(기타 KPI 부모), AC0146(기타 KPI 자식)은 코드·sortOrder 수정 불가.</p>
 */
public interface MeasureAccountUpdateUseCase {

    String update(String code, MeasureAccountUpdateCommand command);
}
