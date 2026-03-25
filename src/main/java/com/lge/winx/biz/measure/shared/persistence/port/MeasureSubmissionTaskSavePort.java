package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionTask;
import java.util.List;

public interface MeasureSubmissionTaskSavePort {

    void saveAll(List<MeasureSubmissionTask> tasks);

    void deleteByMeasureSubmissionId(Long measureSubmissionId);
}
