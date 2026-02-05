package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.query.NodeMeasureListQueryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeMeasureQueryAdapter implements NodeMeasureQueryPort {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMeasureListQueryRepository nodeMeasureListQueryRepository;

    @Override
    public boolean existsByNodeInitiativeIdAndName(Long initiativeId, String name) {
        return nodeMeasureRepository.existsByNodeBusinessIdAndName(initiativeId, name);
    }

    @Override
    public Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request) {
        return nodeMeasureListQueryRepository.findAll(pageable, request, java.time.LocalDate.now());
    }

    @Override
    public java.util.Optional<com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure> findById(Long id) {
        return nodeMeasureRepository.findById(id);
    }
}
