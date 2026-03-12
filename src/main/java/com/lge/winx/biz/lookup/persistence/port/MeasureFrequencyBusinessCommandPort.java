package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequencyBusiness;
import java.util.Optional;

/** Measure Frequency 사업별 활성 설정 등록/수정용 Port. */
public interface MeasureFrequencyBusinessCommandPort {

    Optional<MeasureFrequencyBusiness> findByMeasureFrequencyCodeAndNodeBusinessId(String code, Long nodeBusinessId);

    MeasureFrequencyBusiness save(MeasureFrequencyBusiness entity);
}
