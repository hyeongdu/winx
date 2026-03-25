package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionTask;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionTaskSavePort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSubmissionTaskRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureSubmissionTaskSaveAdapter implements MeasureSubmissionTaskSavePort {

    private final MeasureSubmissionTaskRepository measureSubmissionTaskRepository;

    @Override
    public void saveAll(List<MeasureSubmissionTask> tasks) {
        measureSubmissionTaskRepository.saveAll(tasks);
    }

    @Override
    public void deleteByMeasureSubmissionId(Long measureSubmissionId) {
        measureSubmissionTaskRepository.deleteByMeasureSubmissionId(measureSubmissionId);
    }
}
