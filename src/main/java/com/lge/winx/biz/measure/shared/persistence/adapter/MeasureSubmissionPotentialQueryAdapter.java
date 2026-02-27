package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSubmissionPotentialDetailRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSubmissionPotentialRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureSubmissionPotentialQueryAdapter implements MeasureSubmissionPotentialQueryPort {

    private final MeasureSubmissionPotentialRepository measureSubmissionPotentialRepository;
    private final MeasureSubmissionPotentialDetailRepository measureSubmissionPotentialDetailRepository;

    @Override
    public List<MeasureSubmissionPotential> findByMeasureSubmissionId(Long measureSubmissionId) {
        return measureSubmissionPotentialRepository.findByMeasureSubmissionId(measureSubmissionId);
    }

    @Override
    public List<MeasureSubmissionPotentialDetail> findDetailByMeasureSubmissionPotentialId(
            Long measureSubmissionPotentialId) {
        return measureSubmissionPotentialDetailRepository
                .findByMeasureSubmissionPotentialId(measureSubmissionPotentialId);
    }
}
