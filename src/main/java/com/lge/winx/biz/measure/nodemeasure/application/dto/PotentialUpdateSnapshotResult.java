package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.util.List;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class PotentialUpdateSnapshotResult {
    private final Long measureId;
    private final Map<Long, MeasurePotential> oldPotentialById;
    private final Map<Long, MeasurePotential> newPotentialById;
    private final Map<Long, List<MeasurePotentialDetail>> oldDetailsByPotentialId;
    private final Map<Long, List<MeasurePotentialDetail>> newDetailsByPotentialId;
}

