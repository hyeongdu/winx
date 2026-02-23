package com.lge.winx.biz.measure.shared.persistence.port;

import com.querydsl.core.Tuple;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MeasurePotentialHistoryQueryPort {
    Optional<Integer> findMaxVersionByMeasurePotentialId(Long measurePotentialId);

    Page<Tuple> findHistoryWithDetailByMeasurePotentialIds(Collection<Long> measurePotentialIds, Pageable pageable);
}
