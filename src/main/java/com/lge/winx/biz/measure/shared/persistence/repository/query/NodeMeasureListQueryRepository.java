package com.lge.winx.biz.measure.shared.persistence.repository.query;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import java.time.LocalDate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NodeMeasureListQueryRepository {
    Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request, LocalDate today);
}
