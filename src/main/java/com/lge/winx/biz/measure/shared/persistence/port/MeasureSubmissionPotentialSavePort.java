package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import java.util.List;

public interface MeasureSubmissionPotentialSavePort {
    MeasureSubmissionPotential save(MeasureSubmissionPotential potential);

    void saveAllDetails(List<MeasureSubmissionPotentialDetail> details);

    void deleteByMeasureSubmissionId(Long measureSubmissionId);

    void deleteDetailsByMeasureSubmissionPotentialIdIn(List<Long> measureSubmissionPotentialIds);
}
