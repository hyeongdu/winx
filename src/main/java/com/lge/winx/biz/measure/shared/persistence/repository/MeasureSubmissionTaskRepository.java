package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionTask;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureSubmissionTaskRepository extends JpaRepository<MeasureSubmissionTask, Long> {

    void deleteByMeasureSubmissionId(Long measureSubmissionId);
}
