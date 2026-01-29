package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.LookupCodeDto;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeDto;
import com.lge.winx.biz.lookup.api.dto.MeasurePeriodItemDto;
import com.lge.winx.biz.lookup.application.port.LookUpCodeUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasurePeriod;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodePort;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LookUpCodeService implements LookUpCodeUseCase {

    private static final String LANG_EN = "ko";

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
    public List<LookupCodeTreeNodeDto> getMeasureAccount(String lang) {
        List<MeasureAccount> flat = lookUpCodePort.getActiveMeasureAccount();
        List<LookupCodeTreeNodeDto> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        List<LookupCodeTreeNodeDto> result = buildAccountTree(nodes);
        return result;
    }

    private List<LookupCodeTreeNodeDto> buildAccountTree(List<LookupCodeTreeNodeDto> nodes) {
        Map<String, List<LookupCodeTreeNodeDto>> byParent = nodes.stream()
                .collect(Collectors.groupingBy(n -> n.getParentCode() != null ? n.getParentCode() : ""));

        for (LookupCodeTreeNodeDto node : nodes) {
            List<LookupCodeTreeNodeDto> children = byParent.getOrDefault(node.getCode(), new ArrayList<>());
            children.sort(Comparator.comparing(LookupCodeTreeNodeDto::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder())));
            node.setChildren(children);
        }

        return nodes.stream()
                .filter(n -> n.getParentCode() == null || n.getParentCode().isBlank())
                .sorted(Comparator.comparing(LookupCodeTreeNodeDto::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private LookupCodeTreeNodeDto toTreeNode(MeasureAccount e, String lang) {
        return LookupCodeTreeNodeDto.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .level(e.getLevel())
                .parentCode(e.getParentCode())
                .sortOrder(e.getSortOrder())
                .children(new ArrayList<>())
                .build();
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
