package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import java.util.List;

public interface MeasureSubmissionPotentialQueryPort {

    List<MeasureSubmissionPotential> findByMeasureSubmissionId(Long measureSubmissionId);

    List<MeasureSubmissionPotentialDetail> findDetailByMeasureSubmissionPotentialId(Long measureSubmissionPotentialId);
}
