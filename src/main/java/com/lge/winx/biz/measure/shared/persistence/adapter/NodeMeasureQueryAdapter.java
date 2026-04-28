package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.shared.persistence.dto.MeasureOwnerTransferListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureListItemDto;
import com.lge.winx.biz.measure.shared.persistence.dto.NodeMeasureYearRangeDto;
import com.lge.winx.biz.measure.shared.persistence.dto.OwnerTransferListFilter;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.projection.NodeMeasureStaffingProjection;
import com.lge.winx.biz.measure.shared.persistence.repository.query.NodeMeasureListQueryRepository;
import com.lge.winx.shared.AppClock;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class NodeMeasureQueryAdapter implements NodeMeasureQueryPort {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMeasureListQueryRepository nodeMeasureListQueryRepository;

    @Override
    public List<NodeMeasure> findByMeasureOwnerId(Long measureOwnerId) {
        return nodeMeasureRepository.findByMeasureOwnerId(measureOwnerId);
    }

    @Override
    public List<NodeMeasure> findByMeasureOwnerIdAndBusinessId(Long measureOwnerId, Long businessId) {
        return nodeMeasureRepository.findByMeasureOwnerIdAndNodeBusinessId(measureOwnerId, businessId);
    }

    @Override
    public List<NodeMeasure> findByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
            Long measureOwnerId, Long businessId, String measureStatusCode, List<String> measureLevelCodes, String search) {
        return nodeMeasureRepository
                .findByMeasureOwnerIdAndNodeBusinessIdAndMeasureStatusCodeAndMeasureLevelCodeIn(
                        measureOwnerId, businessId, measureStatusCode, measureLevelCodes, search);
    }

    @Override
    public List<NodeMeasure> findByBusinessIdAndStatusAndLevel(
            Long businessId, String measureStatusCode, List<String> measureLevelCodes, String search) {
        return nodeMeasureRepository
                .findByNodeBusinessIdAndMeasureStatusCodeAndMeasureLevelCodeIn(
                        businessId, measureStatusCode, measureLevelCodes, search);
    }

    @Override
    public Page<NodeMeasure> findPageByMeasureOwnerIdAndBusinessIdAndStatusAndLevel(
            Long measureOwnerId, Long businessId, String measureStatusCode, List<String> measureLevelCodes, String search, Pageable pageable) {
        return nodeMeasureRepository
                .findPageByMeasureOwnerIdAndNodeBusinessIdAndMeasureStatusCodeAndMeasureLevelCodeIn(
                        measureOwnerId, businessId, measureStatusCode, measureLevelCodes, search, pageable);
    }

    @Override
    public Page<NodeMeasure> findPageByBusinessIdAndStatusAndLevel(
            Long businessId, String measureStatusCode, List<String> measureLevelCodes, String search, Pageable pageable) {
        return nodeMeasureRepository
                .findPageByNodeBusinessIdAndMeasureStatusCodeAndMeasureLevelCodeIn(
                        businessId, measureStatusCode, measureLevelCodes, search, pageable);
    }

    @Override
    public List<NodeMeasure> findByNodeBusinessIdAndMeasureLevelCodeInAndMeasureStatusCodeAndIsActiveTrue(
            Long businessId, List<String> measureLevelCodes, String measureStatusCode) {
        return nodeMeasureRepository
                .findByNodeBusinessIdAndMeasureLevelCodeInAndMeasureStatusCodeAndIsActiveTrue(
                        businessId, measureLevelCodes, measureStatusCode);
    }

    @Override
    public boolean existsByNodeInitiativeIdAndName(Long initiativeId, String name) {
        return nodeMeasureRepository.existsByNodeInitiativeIdAndName(initiativeId, name);
    }

    @Override
    public Page<NodeMeasureListItemDto> findAll(Pageable pageable, NodeMeasureListRequest request, java.util.List<Long> ownerKeywordIds, java.util.List<String> departmentKeywordCodes) {
        return nodeMeasureListQueryRepository.findAll(pageable, request, AppClock.today(), ownerKeywordIds, departmentKeywordCodes);
    }

    @Override
    public Optional<NodeMeasure> findById(Long id) {
        return nodeMeasureRepository.findById(id);
    }

    @Override
    public List<NodeMeasure> findAllById(Iterable<Long> ids) {
        return nodeMeasureRepository.findAllById(ids);
    }

    @Override
    public Optional<NodeMeasureStaffingProjection> findStaffingByMeasureId(Long id) {
        return nodeMeasureRepository.findStaffingByMeasureId(id);
    }

    @Override
    public Optional<NodeMeasureYearRangeDto> findYearRangeByBusinessId(Long businessId) {
        NodeMeasureYearRangeDto range = nodeMeasureRepository.findYearRangeByBusinessId(businessId);
        if (range == null || range.getStartYear() == null || range.getEndYear() == null) {
            return Optional.empty();
        }
        return Optional.of(range);
    }

    @Override
    public java.util.List<NodeMeasure> findByNodeBusinessIdAndYearAndIsActive(Long businessId, Integer year,
            Boolean isActive, String keyword) {
        return nodeMeasureRepository.findByNodeBusinessIdAndYearAndIsActive(businessId, year, isActive, keyword);
    }

    @Override
    public java.util.List<NodeMeasure> findOptions() {
        return nodeMeasureRepository.findOptions();
    }

    @Override
    public Page<MeasureOwnerTransferListItemDto> findForOwnerTransferList(Pageable pageable,
            OwnerTransferListFilter filter) {
        return nodeMeasureListQueryRepository.findForOwnerTransferList(pageable, filter);
    }
}
