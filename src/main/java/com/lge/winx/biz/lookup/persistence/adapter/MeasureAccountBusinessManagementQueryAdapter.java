package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccountBusiness;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountBusinessManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountBusinessJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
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

        // 페이지네이션 적용
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), withEffectiveActive.size());
        List<MeasureAccount> pageContent = start < withEffectiveActive.size()
                ? withEffectiveActive.subList(start, end)
                : List.of();

        return new PageImpl<>(pageContent, pageable, withEffectiveActive.size());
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
