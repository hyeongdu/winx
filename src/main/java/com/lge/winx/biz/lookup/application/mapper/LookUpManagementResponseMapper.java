package com.lge.winx.biz.lookup.application.mapper;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountLevelInfo;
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

    /**
     * @param e 계정 (level1 또는 level2)
     * @param parent level2인 경우 부모 계정, level1인 경우 null
     */
    public MeasureAccountManagementResponse toMeasureAccountResponse(MeasureAccount e, MeasureAccount parent) {
        MeasureAccountLevelInfo level1Info;
        MeasureAccountLevelInfo level2Info;
        if (e.getLevel() != null && e.getLevel() == 2 && parent != null) {
            level1Info = toLevelInfo(parent);
            level2Info = toLevelInfo(e);
        } else {
            level1Info = toLevelInfo(e);
            level2Info = null;
        }
        return MeasureAccountManagementResponse.builder()
                .level1(level1Info)
                .level2(level2Info)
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

    private static MeasureAccountLevelInfo toLevelInfo(MeasureAccount e) {
        return MeasureAccountLevelInfo.builder()
                .code(e.getCode())
                .name(e.getName())
                .nameEn(e.getNameEn())
                .build();
    }
}
