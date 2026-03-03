package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureSubmissionPotentialDetailRepository
        extends JpaRepository<MeasureSubmissionPotentialDetail, Long> {

    List<MeasureSubmissionPotentialDetail> findByMeasureSubmissionPotentialId(Long measureSubmissionPotentialId);

    void deleteByMeasureSubmissionPotentialIdIn(List<Long> measureSubmissionPotentialIds);
}
