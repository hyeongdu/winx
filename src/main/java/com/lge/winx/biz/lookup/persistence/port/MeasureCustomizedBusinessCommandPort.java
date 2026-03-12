package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomizedBusiness;
import java.util.Optional;

/** Measure Customized 사업별 활성 설정 등록/수정용 Port. */
public interface MeasureCustomizedBusinessCommandPort {

    Optional<MeasureCustomizedBusiness> findByMeasureCustomizedCodeAndNodeBusinessId(String code, Long nodeBusinessId);

    MeasureCustomizedBusiness save(MeasureCustomizedBusiness entity);
}
