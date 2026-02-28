package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;

public interface MeasureSubmissionSavePort {
    MeasureSubmission save(MeasureSubmission submission);
}
