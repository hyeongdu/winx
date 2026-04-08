package com.lge.winx.biz.measure.shared.persistence.repository.query;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureOwnerTransferListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.OwnerTransferListFilter;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NodeMeasureListQueryRepository {
    Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request, LocalDate today, List<Long> ownerKeywordIds, List<String> departmentKeywordCodes);

    /**
     * Measure 소유자 이관 대상 목록 조회. isActive=true, keyword/nodeType/nodeId/권한(restrictToContextUser) 적용.
     */
    Page<MeasureOwnerTransferListItemDto> findForOwnerTransferList(Pageable pageable, OwnerTransferListFilter filter);
}
