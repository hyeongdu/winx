package com.lge.winx.biz.freezing.persistence.port;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import java.util.List;
import java.util.Optional;

public interface DeadlineSettingQueryPort {

    Optional<DeadlineSetting> findActiveByBusinessId(Long businessId);

    /** 활성화된 마감일 설정 전체 조회 (일배치 등에서 사용) */
    List<DeadlineSetting> findAllActive();
}
