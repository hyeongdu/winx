package com.lge.winx.biz.measure.report.persistence.repository;

import com.lge.winx.biz.measure.report.persistence.entity.ReportPivot;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReportPivotRepository extends JpaRepository<ReportPivot, Long> {

    List<ReportPivot> findAllByNodeBusinessId(Long nodeBusinessId);

}
