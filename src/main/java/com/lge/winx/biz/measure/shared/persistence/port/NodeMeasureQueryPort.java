package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.projection.NodeMeasureStaffingProjection;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NodeMeasureQueryPort {
    boolean existsByNodeInitiativeIdAndName(Long initiativeId, String name);

    Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request);

    Optional<NodeMeasure> findById(Long id);

    Optional<NodeMeasureStaffingProjection> findStaffingByMeasureId(Long id);

    Optional<NodeMeasureYearRangeDto> findYearRangeByBusinessId(Long businessId);

    /**
     * businessId 기준 조회, year/isActive/keyword 선택 조건.
     * keyword가 있으면 name 또는 trackingId에 포함된 경우만 반환.
     */
    java.util.List<NodeMeasure> findByNodeBusinessIdAndYearAndIsActive(Long businessId, Integer year, Boolean isActive, String keyword);
}
