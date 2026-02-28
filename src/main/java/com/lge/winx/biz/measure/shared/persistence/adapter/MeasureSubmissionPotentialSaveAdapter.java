package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialSavePort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSubmissionPotentialDetailRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSubmissionPotentialRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureSubmissionPotentialSaveAdapter implements MeasureSubmissionPotentialSavePort {

    private final MeasureSubmissionPotentialRepository measureSubmissionPotentialRepository;
    private final MeasureSubmissionPotentialDetailRepository measureSubmissionPotentialDetailRepository;

    @Override
    public MeasureSubmissionPotential save(MeasureSubmissionPotential potential) {
        return measureSubmissionPotentialRepository.save(potential);
    }

    @Override
    public void saveAllDetails(List<MeasureSubmissionPotentialDetail> details) {
        measureSubmissionPotentialDetailRepository.saveAll(details);
    }

    @Override
    public void deleteByMeasureSubmissionId(Long measureSubmissionId) {
        measureSubmissionPotentialRepository.deleteByMeasureSubmissionId(measureSubmissionId);
    }

    @Override
    public void deleteDetailsByMeasureSubmissionPotentialIdIn(List<Long> measureSubmissionPotentialIds) {
        if (measureSubmissionPotentialIds.isEmpty()) {
            return;
        }
        measureSubmissionPotentialDetailRepository
                .deleteByMeasureSubmissionPotentialIdIn(measureSubmissionPotentialIds);
    }
}
