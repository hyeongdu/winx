package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureCustomizedManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureFrequencyManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasurePeriodManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureTypeManagementResponse;
import com.lge.winx.biz.lookup.application.dto.ManagementListFilter;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.application.port.LookUpCodeManagementQueryUseCase;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasurePeriod;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LookUpCodeManagementQueryService implements LookUpCodeManagementQueryUseCase {

    private final LookUpCodeManagementQueryPort lookUpCodeManagementQueryPort;

    @Override
    public Page<MeasureTypeManagementResponse> getMeasureTypeForManagement(ManagementListFilter filter, Pageable pageable) {
        return lookUpCodeManagementQueryPort.findMeasureTypeForManagement(filter, pageable)
                .map(this::toTypeManagementResponse);
    }

    @Override
    public List<MeasureFrequencyManagementResponse> getMeasureFrequencyForManagement() {
        return lookUpCodeManagementQueryPort.findAllMeasureFrequencyOrderBySortOrderAsc().stream()
                .map(this::toFrequencyManagementResponse)
                .toList();
    }

    @Override
    public List<MeasureCustomizedManagementResponse> getMeasureCustomizedForManagement() {
        return lookUpCodeManagementQueryPort.findAllMeasureCustomizedOrderBySortOrderAsc().stream()
                .map(this::toCustomizedManagementResponse)
                .toList();
    }

    @Override
    public List<MeasureAccountManagementResponse> getMeasureAccountForManagement() {
        return lookUpCodeManagementQueryPort.findAllMeasureAccountOrderBySortOrderAsc().stream()
                .map(this::toAccountManagementResponse)
                .toList();
    }

    @Override
    public List<MeasurePeriodManagementResponse> getMeasurePeriodForManagement() {
        return lookUpCodeManagementQueryPort.findAllMeasurePeriodOrderByYearAsc().stream()
                .map(this::toPeriodManagementResponse)
                .toList();
    }

    @Override
    public Page<MeasureFrequencyManagementResponse> getMeasureFrequencyForManagement(ManagementListFilter filter, Pageable pageable) {
        return lookUpCodeManagementQueryPort.findMeasureFrequencyForManagement(filter, pageable)
                .map(this::toFrequencyManagementResponse);
    }

    @Override
    public Page<MeasureCustomizedManagementResponse> getMeasureCustomizedForManagement(ManagementListFilter filter, Pageable pageable) {
        return lookUpCodeManagementQueryPort.findMeasureCustomizedForManagement(filter, pageable)
                .map(this::toCustomizedManagementResponse);
    }

    @Override
    public Page<MeasureAccountManagementResponse> getMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable) {
        return lookUpCodeManagementQueryPort.findMeasureAccountForManagement(filter, pageable)
                .map(this::toAccountManagementResponse);
    }

    @Override
    public Page<MeasurePeriodManagementResponse> getMeasurePeriodForManagement(ManagementListFilter filter, Pageable pageable) {
        return lookUpCodeManagementQueryPort.findMeasurePeriodForManagement(filter, pageable)
                .map(this::toPeriodManagementResponse);
    }

    private MeasureTypeManagementResponse toTypeManagementResponse(MeasureType e) {
        return MeasureTypeManagementResponse.builder()
                .code(e.getCode())
                .name(e.getName())
                .nameEn(e.getNameEn())
                .description(e.getDescription())
                .sortOrder(e.getSortOrder())
                .isActive(e.getIsActive())
                .regId(e.getRegId())
                .regDtm(e.getRegDtm())
                .updId(e.getUpdId())
                .updDtm(e.getUpdDtm())
                .build();
    }

    private MeasureFrequencyManagementResponse toFrequencyManagementResponse(MeasureFrequency e) {
        return MeasureFrequencyManagementResponse.builder()
                .code(e.getCode())
                .name(e.getName())
                .nameEn(e.getNameEn())
                .description(e.getDescription())
                .sortOrder(e.getSortOrder())
                .isActive(e.getIsActive())
                .regId(e.getRegId())
                .regDtm(e.getRegDtm())
                .updId(e.getUpdId())
                .updDtm(e.getUpdDtm())
                .build();
    }

    private MeasureCustomizedManagementResponse toCustomizedManagementResponse(MeasureCustomized e) {
        return MeasureCustomizedManagementResponse.builder()
                .code(e.getCode())
                .name(e.getName())
                .description(e.getDescription())
                .sortOrder(e.getSortOrder())
                .isActive(e.getIsActive())
                .regId(e.getRegId())
                .regDtm(e.getRegDtm())
                .updId(e.getUpdId())
                .updDtm(e.getUpdDtm())
                .build();
    }

    private MeasureAccountManagementResponse toAccountManagementResponse(MeasureAccount e) {
        return MeasureAccountManagementResponse.builder()
                .code(e.getCode())
                .level(e.getLevel())
                .parentCode(e.getParentCode())
                .name(e.getName())
                .nameEn(e.getNameEn())
                .description(e.getDescription())
                .sortOrder(e.getSortOrder())
                .isTotal(e.getIsTotal())
                .isDisplay(e.getIsDisplay())
                .isActive(e.getIsActive())
                .regId(e.getRegId())
                .regDtm(e.getRegDtm())
                .updId(e.getUpdId())
                .updDtm(e.getUpdDtm())
                .build();
    }

    private MeasurePeriodManagementResponse toPeriodManagementResponse(MeasurePeriod e) {
        return MeasurePeriodManagementResponse.builder()
                .cd(e.getCd())
                .year(e.getYear())
                .isStartYear(e.getIsStartYear())
                .isActive(e.getIsActive())
                .regId(e.getRegId())
                .regDtm(e.getRegDtm())
                .updId(e.getUpdId())
                .updDtm(e.getUpdDtm())
                .build();
    }
}
