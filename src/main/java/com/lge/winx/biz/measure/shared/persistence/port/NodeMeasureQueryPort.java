package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NodeMeasureQueryPort {
    boolean existsByNodeInitiativeIdAndName(Long initiativeId, String name);

    Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request);

    Optional<NodeMeasure> findById(Long id);

    Optional<NodeMeasureYearRangeDto> findYearRangeByBusinessId(Long businessId);
}
