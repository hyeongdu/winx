package com.lge.winx.biz.measure.potential.persistence.port;

import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanSaveCommand;
import java.util.List;

public interface MeasurePotentialPlanCommandPort {

    /**
     * 해당 measure에 potential plan이 하나라도 존재하는지 여부.
     */
    boolean hasAnyByNodeMeasureId(Long nodeMeasureId);

    /**
     * 최초등록: 해당 measure에 potential plan + detail만 insert(기존 건 삭제/갱신 없음).
     */
    void insertAll(Long nodeMeasureId, List<PotentialPlanSaveCommand> list, String regId);

    /**
     * plan 한 건과 그 detail 전부 삭제(FK 제약으로 detail 선삭제).
     */
    void deletePlanWithDetails(Long planId);

    /**
     * plan 한 건 수정(plan 필드만, detail은 별도 delete/update/insert 호출).
     */
    void updatePlan(Long planId, PotentialPlanSaveCommand planCmd, String regId);

    /**
     * detail 한 건 삭제.
     */
    void deleteDetail(Long detailId);

    /**
     * detail 한 건 수정.
     */
    void updateDetail(Long detailId, PotentialPlanDetailSaveCommand cmd, String regId);

    /**
     * detail 한 건 insert.
     */
    void insertDetail(Long planId, PotentialPlanDetailSaveCommand cmd, String regId);

    /**
     * plan 한 건 + detail 목록 insert.
     */
    void insertPlanWithDetails(Long nodeMeasureId, PotentialPlanSaveCommand planCmd, List<PotentialPlanDetailSaveCommand> detailList, String regId);
}
