package com.lge.winx.biz.freezing.application.port;

import com.lge.winx.biz.freezing.api.dto.req.DeadlineSettingAutoReq;
import com.lge.winx.biz.freezing.api.dto.req.DeadlineSettingManualReq;

public interface DeadlineSettingCommandUseCase {
    void saveAutomatic(DeadlineSettingAutoReq req);

    void saveManual(DeadlineSettingManualReq req);
}
