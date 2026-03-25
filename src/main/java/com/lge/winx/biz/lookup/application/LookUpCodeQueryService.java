package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.api.dto.LookupCodeTreeNodeResponse;
import com.lge.winx.biz.lookup.application.port.LookUpCodeQueryUseCase;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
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

    // lang 파라미터가 "en" 또는 "en-*" 형태일 때 영문(name_en/nameEn)을 사용
    private static final String LANG_EN = "en";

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
        flat = excludeForNormalTree(flat);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Boolean isActive) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getMeasureAccountByIsActive(isActive);
        flat = excludeForNormalTree(flat);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureAccount(String lang, Long nodeBusinessId, Boolean isActive) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getMeasureAccountByIsActive(isActive, nodeBusinessId);
        flat = excludeForNormalTree(flat);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureOhAccount(String lang) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getActiveMeasureAccount();
        flat = excludeForOhTree(flat);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureOhAccount(String lang, Long nodeBusinessId, Boolean isActive) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getMeasureAccountByIsActive(isActive, nodeBusinessId);
        flat = excludeForOhTree(flat);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureAccountExcludeSystemCodes(String lang, Long nodeBusinessId, Boolean isActive) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getMeasureAccountByIsActive(isActive, nodeBusinessId);
        flat = excludeForByActive(flat);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildAccountTree(nodes);
    }

    private List<MeasureAccount> excludeForByActive(List<MeasureAccount> flat) {
        List<String> excludeCodes = MeasureAccountExcludedFromManagement.getCodes();
        return flat.stream()
                .filter(e -> !excludeCodes.contains(e.getCode()))
                .toList();
    }

    private List<MeasureAccount> excludeForNormalTree(List<MeasureAccount> flat) {
        String notApplicableCode = MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode();
        return flat.stream()
                .filter(e -> !notApplicableCode.equals(e.getCode()))
                .toList();
    }

    private List<MeasureAccount> excludeForOhTree(List<MeasureAccount> flat) {
        String othersKpisCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode();
        String othersKpisChildCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        return flat.stream()
                .filter(e -> !othersKpisCode.equals(e.getCode()) && !othersKpisChildCode.equals(e.getCode()))
                .toList();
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
