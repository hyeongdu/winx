package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLog;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureLogJpaRepository extends JpaRepository<MeasureLog, Long> {

    boolean existsByNodeMeasureIdAndMeasureLogTargetCodeInAndRegDtmAfter(
            Long nodeMeasureId, List<String> measureLogTargetCodes, LocalDateTime regDtm);
}
