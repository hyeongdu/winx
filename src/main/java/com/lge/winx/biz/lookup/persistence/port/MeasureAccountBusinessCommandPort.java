package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccountBusiness;
import java.util.Optional;

/** Measure Account 사업별 활성 설정 등록/수정용 Port. */
public interface MeasureAccountBusinessCommandPort {

    Optional<MeasureAccountBusiness> findByMeasureAccountCodeAndNodeBusinessId(String code, Long nodeBusinessId);

    MeasureAccountBusiness save(MeasureAccountBusiness entity);
}
