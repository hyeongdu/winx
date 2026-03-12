package com.lge.winx.biz.freezing.persistence.port;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import java.util.Optional;

public interface DeadlineSettingQueryPort {
    Optional<DeadlineSetting> findActiveByBusinessId(Long businessId);
}
