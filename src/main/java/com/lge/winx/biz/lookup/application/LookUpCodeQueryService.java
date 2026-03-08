package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeResponse;
import com.lge.winx.biz.lookup.application.port.LookUpCodeQueryUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.lge.winx.shared.logging.LogTraceAop;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
@LogTraceAop(printParam = true)
public class LookUpCodeQueryService implements LookUpCodeQueryUseCase {

    private static final String LANG_EN = "ko";

    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    @Override
    public List<LookupCodeResponse> getMeasureType(String lang) {
        List<LookupCodeResponse> result = lookUpCodeQueryPort.getActiveMeasureType().stream()
                .map(e -> toLookupCodeResponse(e, lang))
                .toList();
        return result;
    }

    @Override
    public List<LookupCodeResponse> getMeasureType(String lang, Long nodeBusinessId, Boolean isActive) {
        List<MeasureType> list = lookUpCodeQueryPort.getMeasureTypeByEffectiveActive(nodeBusinessId, isActive);
        return list.stream().map(e -> toLookupCodeResponse(e, lang)).toList();
    }

    @Override
    public List<LookupCodeResponse> getMeasureFrequency(String lang) {
        List<LookupCodeResponse> result = lookUpCodeQueryPort.getActiveMeasureFrequency().stream()
                .map(e -> toLookupCodeResponse(e, lang))
                .toList();
        return result;
    }

    @Override
    public List<LookupCodeResponse> getMeasureFrequency(String lang, Long nodeBusinessId, Boolean isActive) {
        List<MeasureFrequency> list = lookUpCodeQueryPort.getMeasureFrequencyByEffectiveActive(nodeBusinessId, isActive);
        return list.stream().map(e -> toLookupCodeResponse(e, lang)).toList();
    }

    @Override
    public List<LookupCodeResponse> getMeasureCustomized(String lang) {
        List<LookupCodeResponse> result = lookUpCodeQueryPort.getActiveMeasureCustomized().stream()
                .map(e -> toLookupCodeResponseFromCustomized(e, lang))
                .toList();
        return result;
    }

    @Override
    public List<LookupCodeResponse> getMeasureCustomized(String lang, Long nodeBusinessId, Boolean isActive) {
        List<MeasureCustomized> list = lookUpCodeQueryPort.getMeasureCustomizedByEffectiveActive(nodeBusinessId, isActive);
        return list.stream().map(e -> toLookupCodeResponseFromCustomized(e, lang)).toList();
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getActiveMeasureAccount();
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Boolean isActive) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getMeasureAccountByIsActive(isActive);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Long nodeBusinessId, Boolean isActive) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getMeasureAccountByIsActive(isActive, nodeBusinessId);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    private List<LookupCodeTreeNodeResponse> buildAccountTree(List<LookupCodeTreeNodeResponse> nodes) {
        Map<String, List<LookupCodeTreeNodeResponse>> byParent = nodes.stream()
                .collect(Collectors.groupingBy(n -> n.getParentCode() != null ? n.getParentCode() : ""));

        for (LookupCodeTreeNodeResponse node : nodes) {
            List<LookupCodeTreeNodeResponse> children = byParent.getOrDefault(node.getCode(), new ArrayList<>());
            children.sort(Comparator.comparing(LookupCodeTreeNodeResponse::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder())));
            node.setChildren(children);
        }

        return nodes.stream()
                .filter(n -> n.getParentCode() == null || n.getParentCode().isBlank())
                .sorted(Comparator.comparing(LookupCodeTreeNodeResponse::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private LookupCodeTreeNodeResponse toTreeNode(MeasureAccount e, String lang) {
        return LookupCodeTreeNodeResponse.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .level(e.getLevel())
                .parentCode(e.getParentCode())
                .sortOrder(e.getSortOrder())
                .children(new ArrayList<>())
                .build();
    }

    private boolean isEnglish(String lang) {
        return lang != null && lang.toLowerCase().startsWith(LANG_EN);
    }

    private LookupCodeResponse toLookupCodeResponse(MeasureType e, String lang) {
        return LookupCodeResponse.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .build();
    }

    private LookupCodeResponse toLookupCodeResponse(MeasureFrequency e, String lang) {
        return LookupCodeResponse.builder()
                .code(e.getCode())
                .name(resolveName(e.getName(), e.getNameEn(), lang))
                .build();
    }

    private LookupCodeResponse toLookupCodeResponseFromCustomized(MeasureCustomized e, String lang) {
        return LookupCodeResponse.builder()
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
}
