package com.lge.winx.biz.measure.shared.persistence.repository.projection;

public interface NodeMeasureStaffingProjection {
    Long getId();

    Long getNodeBusinessId();

    Long getPmoId();

    Long getModuleLeaderId();

    Long getModuleControllerId();

    Long getBoardCoachId();

    Long getMeasureOwnerId();
}
