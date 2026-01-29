package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.LookupCodeDto;
import com.lge.winx.biz.lookup.api.dto.MeasurePeriodItemDto;
import com.lge.winx.biz.lookup.application.port.LookUpCodeUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasurePeriod;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodePort;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LookUpCodeService implements LookUpCodeUseCase {

    private static final String LANG_EN = "en";

    private final LookUpCodePort lookUpCodePort;

    @Override
    public List<LookupCodeDto> getMeasureType(String lang) {
        List<LookupCodeDto> result = lookUpCodePort.getActiveMeasureType().stream()
                .map(e -> toLookupItemDto(e, lang))
                .toList();
        return result;
    }

    @Override
    public List<LookupCodeDto> getMeasureFrequency(String lang) {
        List<LookupCodeDto> result = lookUpCodePort.getActiveMeasureFrequency().stream()
                .map(e -> toLookupItemDto(e, lang))
                .toList();
        return result;
    }

    @Override
    public List<LookupCodeDto> getMeasureCustomized(String lang) {
        List<LookupCodeDto> result = lookUpCodePort.getActiveMeasureCustomized().stream()
                .map(e -> toLookupItemDtoFromCustomized(e, lang))
                .toList();
        return result;
    }

    @Override
    public List<LookupCodeDto> getMeasureAccount(String lang) {
        List<LookupCodeDto> result = lookUpCodePort.getActiveMeasureAccount().stream()
                .map(e -> toLookupItemDto(e, lang))
                .toList();
        return result;
    }

    @Override
    public List<MeasurePeriodItemDto> getMeasurePeriod() {
        List<MeasurePeriodItemDto> result = lookUpCodePort.getActiveMeasurePeriod().stream()
                .map(this::toMeasurePeriodItemDto)
                .toList();
        return result;
    }

    private boolean isEnglish(String lang) {
        return lang != null && lang.toLowerCase().startsWith(LANG_EN);
    }

    private LookupCodeDto toLookupItemDto(MeasureType e, String lang) {
        return LookupCodeDto.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .build();
    }

    private LookupCodeDto toLookupItemDto(MeasureFrequency e, String lang) {
        return LookupCodeDto.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .build();
    }

    private LookupCodeDto toLookupItemDtoFromCustomized(MeasureCustomized e, String lang) {
        return LookupCodeDto.builder()
                .code(e.getCode())
                .name(e.getName())
                .build();
    }

    private LookupCodeDto toLookupItemDto(MeasureAccount e, String lang) {
        return LookupCodeDto.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .build();
    }

    private String resolveName(String name, String nameEn, String lang) {
        if (isEnglish(lang) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name != null ? name : "";
    }

    private MeasurePeriodItemDto toMeasurePeriodItemDto(MeasurePeriod e) {
        return MeasurePeriodItemDto.builder()
                .cd(e.getCd())
                .year(e.getYear())
                .isStartYear(e.getIsStartYear())
                .build();
    }
}
