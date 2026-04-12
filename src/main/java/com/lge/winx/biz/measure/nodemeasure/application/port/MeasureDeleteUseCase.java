package com.lge.winx.biz.measure.nodemeasure.application.port;

import java.time.LocalDateTime;

/*
*
* TODO: delete 조건 확인 필요
* */
public interface MeasureDeleteUseCase {
    void delete(Long businessId, Long measureId);

    /**
     * 영구삭제: 이미 비활성화(is_active=false)된 measure의 이름 mangling(__DELETED__{uuid8}) + is_active=false 재확인 + upd_id/upd_dtm 갱신.
     * NodePermanentDeleteService에서 위임.
     */
    void permanentDelete(Long businessId, Long measureId, String updId, LocalDateTime updDtm);
}
