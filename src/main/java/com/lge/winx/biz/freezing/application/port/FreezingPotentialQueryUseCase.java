package com.lge.winx.biz.freezing.application.port;

import com.lge.winx.biz.freezing.api.dto.res.FreezingPotentialHistoryRes;
import com.lge.winx.shared.paging.PageRes;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface FreezingPotentialQueryUseCase {
    PageRes<List<FreezingPotentialHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId);

    FreezingPotentialHistoryRes getCurrent(Long nodeBusinessId);
}
