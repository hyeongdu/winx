package com.lge.winx.biz.measure.measureLog.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureLogRepository extends JpaRepository<MeasureLog, Long> {
}
