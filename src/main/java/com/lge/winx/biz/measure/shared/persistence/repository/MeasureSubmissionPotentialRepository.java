package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureSubmissionPotentialRepository extends JpaRepository<MeasureSubmissionPotential, Long> {

    List<MeasureSubmissionPotential> findByMeasureSubmissionId(Long measureSubmissionId);

    void deleteByMeasureSubmissionId(Long measureSubmissionId);
}
