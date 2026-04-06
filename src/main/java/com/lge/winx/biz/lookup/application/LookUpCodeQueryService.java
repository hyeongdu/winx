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
import java.util.Set;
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
        return buildOhAccountTree(nodes);
    }

    @Override
    public List<LookupCodeTreeNodeResponse> getMeasureOhAccount(String lang, Long nodeBusinessId, Boolean isActive) {
        List<MeasureAccount> flat = lookUpCodeQueryPort.getMeasureAccountByIsActive(isActive, nodeBusinessId);
        flat = excludeForOhTree(flat);
        List<LookupCodeTreeNodeResponse> nodes = flat.stream()
                .map(e -> toTreeNode(e, lang))
                .toList();
        return buildOhAccountTree(nodes);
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

    /**
     * Measure OH Account 조회({@link #getMeasureOhAccount}) 전용 정렬 대상 코드.
     * <p>DB의 sort_order를 바꾸지 않고, 응답 트리에서만 Not Applicable 부모·자식을 형제 중 맨 뒤로 보낸다.
     * {@link MeasureAccountExcludedFromManagement} 정의와 동일한 코드값을 쓴다.
     */
    private static final Set<String> OH_ACCOUNT_SORT_LAST_CODES = Set.of(
            MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode(),
            MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode());

    private List<LookupCodeTreeNodeResponse> buildAccountTree(List<LookupCodeTreeNodeResponse> nodes) {
        return buildAccountTree(nodes, Comparator.comparing(LookupCodeTreeNodeResponse::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder())));
    }

    /**
     * OH용 계정 트리: 기타(KPIs) 계정은 이미 {@link #excludeForOhTree}에서 제외된 상태의 노드 목록을 받는다.
     * <ol>
     *   <li>형제 간 정렬: 위 {@link #OH_ACCOUNT_SORT_LAST_CODES}에 해당하면 그다음, 아니면 DB sortOrder 순</li>
     *   <li>각 형제 그룹(루트·각 부모의 children)마다 응답 {@code sortOrder}를 1..n으로 다시 부여해 화면 순서와 일치시킴</li>
     * </ol>
     */
    private List<LookupCodeTreeNodeResponse> buildOhAccountTree(List<LookupCodeTreeNodeResponse> nodes) {
        Comparator<LookupCodeTreeNodeResponse> siblingOrder = Comparator
                // false(일반 노드) 먼저, true(Not Applicable 계열) 나중 — 동률이면 DB sortOrder
                .comparing((LookupCodeTreeNodeResponse n) -> OH_ACCOUNT_SORT_LAST_CODES.contains(n.getCode()))
                .thenComparing(LookupCodeTreeNodeResponse::getSortOrder, Comparator.nullsLast(Comparator.naturalOrder()));
        List<LookupCodeTreeNodeResponse> roots = buildAccountTree(nodes, siblingOrder);
        applyOhSequentialSortOrder(roots);
        return roots;
    }

    /**
     * 루트 형제 목록부터 {@code sortOrder}를 1부터 연번 부여하고, 각 노드의 자식에 대해 재귀적으로 동일 처리.
     */
    private void applyOhSequentialSortOrder(List<LookupCodeTreeNodeResponse> roots) {
        renumberSiblingSortOrders(roots);
        for (LookupCodeTreeNodeResponse root : roots) {
            applyOhSequentialSortOrderRecursive(root);
        }
    }

    /** 자식이 있는 노드만 내려가며, 매 레벨의 형제 리스트에 대해 {@link #renumberSiblingSortOrders} 적용 */
    private void applyOhSequentialSortOrderRecursive(LookupCodeTreeNodeResponse node) {
        List<LookupCodeTreeNodeResponse> children = node.getChildren();
        if (children == null || children.isEmpty()) {
            return;
        }
        renumberSiblingSortOrders(children);
        for (LookupCodeTreeNodeResponse child : children) {
            applyOhSequentialSortOrderRecursive(child);
        }
    }

    /**
     * 같은 부모 아래 형제들만 대상으로 {@code sortOrder}를 1, 2, … 로 덮어쓴다.
     * <p>일부만 바꾸지 않는 이유: DB에 null인 sortOrder가 섞이면 클라이언트 단순 정렬과 트리 순서가 어긋날 수 있음.
     */
    private static void renumberSiblingSortOrders(List<LookupCodeTreeNodeResponse> siblings) {
        int order = 1;
        for (LookupCodeTreeNodeResponse n : siblings) {
            n.setSortOrder(order++);
        }
    }

    /**
     * flat 노드 목록을 parent_code 기준으로 트리로 묶고, 형제 정렬에 {@code siblingOrder}를 사용한다.
     */
    private List<LookupCodeTreeNodeResponse> buildAccountTree(
            List<LookupCodeTreeNodeResponse> nodes,
            Comparator<LookupCodeTreeNodeResponse> siblingOrder) {
        Map<String, List<LookupCodeTreeNodeResponse>> byParent = nodes.stream()
                .collect(Collectors.groupingBy(n -> n.getParentCode() != null ? n.getParentCode() : ""));

        for (LookupCodeTreeNodeResponse node : nodes) {
            List<LookupCodeTreeNodeResponse> children = byParent.getOrDefault(node.getCode(), new ArrayList<>());
            children.sort(siblingOrder);
            node.setChildren(children);
        }

        return nodes.stream()
                .filter(n -> n.getParentCode() == null || n.getParentCode().isBlank())
                .sorted(siblingOrder)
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
