package com.lge.winx.biz.lookup.application.mapper;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureCustomizedManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureFrequencyManagementResponse;
import com.lge.winx.biz.lookup.api.dto.management.MeasureTypeManagementResponse;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import org.springframework.stereotype.Component;

/** Lookup 관리 목록 조회용 Entity → Response 공통 매퍼. */
@Component
public class LookUpManagementResponseMapper {

    public MeasureTypeManagementResponse toMeasureTypeResponse(MeasureType e) {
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

    public MeasureFrequencyManagementResponse toMeasureFrequencyResponse(MeasureFrequency e) {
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

    public MeasureCustomizedManagementResponse toMeasureCustomizedResponse(MeasureCustomized e) {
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

    public MeasureAccountManagementResponse toMeasureAccountResponse(MeasureAccount e) {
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
}
