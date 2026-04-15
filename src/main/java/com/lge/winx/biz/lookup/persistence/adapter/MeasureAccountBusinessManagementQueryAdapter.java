package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccountBusiness;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountBusinessManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountBusinessJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureAccountBusinessManagementQueryAdapter implements MeasureAccountBusinessManagementQueryPort {

    private static final String SORT_ORDER_PARENT_CHILD = "sortOrderParentChild";
    private final MeasureAccountJpaRepository measureAccountJpaRepository;
    private final MeasureAccountBusinessJpaRepository measureAccountBusinessJpaRepository;

    @Override
    public Page<MeasureAccount> findMeasureAccountForManagementByBusiness(BusinessManagementListFilter filter, Pageable pageable) {
        // 마스터 테이블 전체 조회
        List<MeasureAccount> allMaster = measureAccountJpaRepository.findAll(Sort.by("sortOrder"));
        
        // 해당 사업의 비즈니스 설정 조회
        Map<String, Boolean> businessActiveMap = measureAccountBusinessJpaRepository
                .findByNodeBusinessId(filter.getNodeBusinessId())
                .stream()
                .collect(Collectors.toMap(
                        MeasureAccountBusiness::getMeasureAccountCode,
                        MeasureAccountBusiness::getIsActive));

        // 시스템 코드 제외 목록
        List<String> excludeCodes = MeasureAccountExcludedFromManagement.getCodes();
        
        // 사업별 조회는 isActive만 measure_account_business를 override로 사용하고,
        // 나머지 필드(name/nameEn/description/sortOrder/level/parentCode 등)는 measure_account(마스터) 값을 유지한다.
        // Fallback 적용: 비즈니스 행 있으면 그 값, 없으면 마스터 is_active
        List<MeasureAccount> withEffectiveActive = allMaster.stream()
                .filter(master -> !excludeCodes.contains(master.getCode())) // 시스템 코드 제외
                .map(master -> {
                    Boolean effectiveActive = businessActiveMap.getOrDefault(
                            master.getCode(),
                            master.getIsActive());
                    MeasureAccount result = new MeasureAccount();
                    result.setCode(master.getCode());
                    result.setLevel(master.getLevel());
                    result.setParentCode(master.getParentCode());
                    result.setName(master.getName());
                    result.setNameEn(master.getNameEn());
                    result.setDescription(master.getDescription());
                    result.setSortOrder(master.getSortOrder());
                    result.setIsTotal(master.getIsTotal());
                    result.setIsDisplay(master.getIsDisplay());
                    result.setIsActive(effectiveActive); // effective is_active
                    result.setRegId(master.getRegId());
                    result.setRegDtm(master.getRegDtm());
                    result.setUpdId(master.getUpdId());
                    result.setUpdDtm(master.getUpdDtm());
                    return result;
                })
                .filter(item -> predicate(filter, item))
                .collect(Collectors.toList());

        Map<String, MeasureAccount> parentLookup = allMaster.stream()
                .filter(master -> !excludeCodes.contains(master.getCode()))
                .collect(Collectors.toMap(MeasureAccount::getCode, item -> item, (a, b) -> a));
        applySort(withEffectiveActive, pageable, parentLookup);

        // 페이지네이션 적용
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), withEffectiveActive.size());
        List<MeasureAccount> pageContent = start < withEffectiveActive.size()
                ? withEffectiveActive.subList(start, end)
                : List.of();

        return new PageImpl<>(pageContent, pageable, withEffectiveActive.size());
    }

    private static void applySort(
            List<MeasureAccount> items, Pageable pageable, Map<String, MeasureAccount> parentLookup) {
        if (items.isEmpty()) {
            return;
        }

        Sort sort = pageable.getSort().isUnsorted()
                ? Sort.by(
                        Sort.Order.asc(SORT_ORDER_PARENT_CHILD),
                        Sort.Order.asc("isActive"))
                : pageable.getSort();

        Comparator<MeasureAccount> comparator = null;
        for (Sort.Order order : sort) {
            String property = order.getProperty();
            boolean asc = order.isAscending();

            if (SORT_ORDER_PARENT_CHILD.equals(property)) {
                Comparator<MeasureAccount> parentSortComparator =
                        Comparator.comparingInt(item -> parentSortKey(item, parentLookup));
                Comparator<MeasureAccount> levelComparator =
                        Comparator.comparingInt(item -> nullSafeInt(item.getLevel()));
                Comparator<MeasureAccount> childSortComparator =
                        Comparator.comparingInt(item -> nullSafeInt(item.getSortOrder()));

                if (!asc) {
                    parentSortComparator = parentSortComparator.reversed();
                    childSortComparator = childSortComparator.reversed();
                }

                comparator = appendComparator(comparator, parentSortComparator);
                comparator = appendComparator(comparator, levelComparator);
                comparator = appendComparator(comparator, childSortComparator);
                continue;
            }

            if ("isActive".equals(property)) {
                Comparator<MeasureAccount> isActiveComparator =
                        Comparator.comparing(item -> Boolean.TRUE.equals(item.getIsActive()));
                comparator = appendComparator(comparator, asc ? isActiveComparator : isActiveComparator.reversed());
                continue;
            }

            if ("sortOrder".equals(property)) {
                Comparator<MeasureAccount> sortOrderComparator =
                        Comparator.comparingInt(item -> nullSafeInt(item.getSortOrder()));
                comparator = appendComparator(comparator, asc ? sortOrderComparator : sortOrderComparator.reversed());
            }
        }

        if (comparator != null) {
            items.sort(comparator);
        }
    }

    private static Comparator<MeasureAccount> appendComparator(
            Comparator<MeasureAccount> current, Comparator<MeasureAccount> next) {
        return current == null ? next : current.thenComparing(next);
    }

    private static int parentSortKey(MeasureAccount item, Map<String, MeasureAccount> parentLookup) {
        if (item.getParentCode() == null || item.getParentCode().isBlank()) {
            return nullSafeInt(item.getSortOrder());
        }
        MeasureAccount parent = parentLookup.get(item.getParentCode());
        if (parent == null) {
            return nullSafeInt(item.getSortOrder());
        }
        return nullSafeInt(parent.getSortOrder());
    }

    private static int nullSafeInt(Integer value) {
        return value != null ? value : Integer.MAX_VALUE;
    }

    private static boolean predicate(BusinessManagementListFilter filter, MeasureAccount item) {
        // 키워드 검색
        if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
            String kw = filter.getKeyword().trim().toLowerCase();
            boolean matchesKeyword = (item.getName() != null && item.getName().toLowerCase().contains(kw))
                    || (item.getNameEn() != null && item.getNameEn().toLowerCase().contains(kw));
            if (!matchesKeyword) {
                return false;
            }
        }
        // 부모 Account 필터: 선택한 부모 본인 + 해당 부모의 직계 자식 조회
        if (filter.getParentCode() != null && !filter.getParentCode().isBlank()) {
            String parentCode = filter.getParentCode().trim();
            boolean isParentSelf = parentCode.equals(item.getCode());
            boolean isChildOfParent = parentCode.equals(item.getParentCode());
            if (!isParentSelf && !isChildOfParent) {
                return false;
            }
        }
        // 자식 Account 필터: 해당 코드 1건만 조회
        if (filter.getChildCode() != null && !filter.getChildCode().isBlank()) {
            String childCode = filter.getChildCode().trim();
            if (!childCode.equals(item.getCode())) {
                return false;
            }
        }
        // 활성 여부 필터
        if (filter.getIsActive() != null) {
            return filter.getIsActive().equals(item.getIsActive());
        }
        return true;
    }
}
