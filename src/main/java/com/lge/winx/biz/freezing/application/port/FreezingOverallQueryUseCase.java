package com.lge.winx.biz.freezing.application.port;

import com.lge.winx.biz.freezing.api.dto.res.FreezingOverallHistoryRes;
import com.lge.winx.shared.paging.PageRes;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface FreezingOverallQueryUseCase {
    PageRes<List<FreezingOverallHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId);

    FreezingOverallHistoryRes getCurrent(Long nodeBusinessId);
}
