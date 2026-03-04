package com.lge.winx.biz.freezing.application.port;

import com.lge.winx.biz.freezing.api.dto.res.DeadlineSettingHistoryRes;
import com.lge.winx.shared.paging.PageRes;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface DeadlineSettingQueryUseCase {
    PageRes<List<DeadlineSettingHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId);

    DeadlineSettingHistoryRes getCurrent(Long nodeBusinessId);
}
