package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureTypeBusiness;
import java.util.Optional;

/** Measure Type 사업별 활성 설정 등록/수정용 Port. */
public interface MeasureTypeBusinessCommandPort {

    Optional<MeasureTypeBusiness> findByMeasureTypeCodeAndNodeBusinessId(String code, Long nodeBusinessId);

    MeasureTypeBusiness save(MeasureTypeBusiness entity);
}
