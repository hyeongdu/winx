package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureOwnerTransferListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto;
import com.lge.winx.biz.measure.shared.persistence.dto.OwnerTransferListFilter;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.projection.NodeMeasureStaffingProjection;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NodeMeasureQueryPort {

    List<NodeMeasure> findByMeasureOwnerId(Long measureOwnerId);

    List<NodeMeasure> findByMeasureOwnerIdAndBusinessId(Long measureOwnerId, Long businessId);

    List<NodeMeasure> findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
            Long measureOwnerId, Long businessId, String measureStatusCode, List<String> measureLevelCodes, String search);

    List<NodeMeasure> findByBusinessIdAndStatusAndLevel(
            Long businessId, String measureStatusCode, List<String> measureLevelCodes, String search);

    Page<NodeMeasure> findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
            Long measureOwnerId, Long businessId, String measureStatusCode, List<String> measureLevelCodes, String search, Pageable pageable);

    Page<NodeMeasure> findPageByBusinessIdAndStatusAndLevel(
            Long businessId, String measureStatusCode, List<String> measureLevelCodes, String search, Pageable pageable);

    /**
     * 사업·레벨(IL2/IL3/IL4)·상태(START) 기준 과제 조회 (마감 7일 전 이메일 대상 등).
     */
    List<NodeMeasure> findByNodeBusinessIdAndMeasureLevelCodeInAndMeasureStatusCodeAndIsActiveTrue(
            Long businessId, List<String> measureLevelCodes, String measureStatusCode);

    boolean existsByNodeInitiativeIdAndName(Long initiativeId, String name);

    Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request, List<Long> ownerKeywordIds, List<String> departmentKeywordCodes);

    Optional<NodeMeasure> findById(Long id);

    List<NodeMeasure> findAllById(Iterable<Long> ids);

    Optional<NodeMeasureStaffingProjection> findStaffingByMeasureId(Long id);

    Optional<NodeMeasureYearRangeDto> findYearRangeByBusinessId(Long businessId);

    /**
     * businessId 기준 조회, year/isActive/keyword 선택 조건.
     * keyword가 있으면 name 또는 trackingId에 포함된 경우만 반환.
     */
    List<NodeMeasure> findByNodeBusinessIdAndYearAndIsActive(Long businessId, Integer year, Boolean isActive,
            String keyword);

    /**
     * Measure 콤보박스용 옵션 조회 (전체 businessId 대상, 활성 상태만 조회).
     */
    List<NodeMeasure> findOptions();

    /**
     * Measure 소유자 이관 대상 목록 조회. isActive=true,
     * keyword/nodeType·nodeId/권한(restrictToContextUser) 적용.
     */
    Page<MeasureOwnerTransferListItemDto> findForOwnerTransferList(Pageable pageable, OwnerTransferListFilter filter);
}
