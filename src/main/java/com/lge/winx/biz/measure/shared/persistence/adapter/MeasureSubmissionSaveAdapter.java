package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionSavePort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureSubmissionSaveAdapter implements MeasureSubmissionSavePort {

    private final MeasureSubmissionRepository measureSubmissionRepository;

    @Override
    public MeasureSubmission save(MeasureSubmission submission) {
        return measureSubmissionRepository.save(submission);
    }
}
