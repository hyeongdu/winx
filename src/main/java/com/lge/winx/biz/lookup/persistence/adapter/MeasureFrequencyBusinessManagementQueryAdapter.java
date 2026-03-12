package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequencyBusiness;
import com.lge.winx.biz.lookup.persistence.port.MeasureFrequencyBusinessManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyBusinessJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyJpaRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureFrequencyBusinessManagementQueryAdapter implements MeasureFrequencyBusinessManagementQueryPort {

    private final MeasureFrequencyJpaRepository measureFrequencyJpaRepository;
    private final MeasureFrequencyBusinessJpaRepository measureFrequencyBusinessJpaRepository;

    @Override
    public Page<MeasureFrequency> findMeasureFrequencyForManagementByBusiness(BusinessManagementListFilter filter, Pageable pageable) {
        // 마스터 테이블 전체 조회
        List<MeasureFrequency> allMaster = measureFrequencyJpaRepository.findAllOrderBySortOrderAsc();
        
        // 해당 사업의 비즈니스 설정 조회
        Map<String, Boolean> businessActiveMap = measureFrequencyBusinessJpaRepository
                .findByNodeBusinessId(filter.getNodeBusinessId())
                .stream()
                .collect(Collectors.toMap(
                        MeasureFrequencyBusiness::getMeasureFrequencyCode,
                        MeasureFrequencyBusiness::getIsActive));

        // Fallback 적용: 비즈니스 행 있으면 그 값, 없으면 마스터 is_active
        List<MeasureFrequency> withEffectiveActive = allMaster.stream()
                .map(master -> {
                    Boolean effectiveActive = businessActiveMap.getOrDefault(
                            master.getCode(),
                            master.getIsActive());
                    MeasureFrequency result = new MeasureFrequency();
                    result.setCode(master.getCode());
                    result.setName(master.getName());
                    result.setNameEn(master.getNameEn());
                    result.setDescription(master.getDescription());
                    result.setSortOrder(master.getSortOrder());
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
        List<MeasureFrequency> pageContent = start < withEffectiveActive.size()
                ? withEffectiveActive.subList(start, end)
                : List.of();

        return new PageImpl<>(pageContent, pageable, withEffectiveActive.size());
    }

    private static boolean predicate(BusinessManagementListFilter filter, MeasureFrequency item) {
        // 키워드 검색
        if (filter.getKeyword() != null && !filter.getKeyword().isBlank()) {
            String kw = filter.getKeyword().trim().toLowerCase();
            boolean matchesKeyword = (item.getName() != null && item.getName().toLowerCase().contains(kw))
                    || (item.getNameEn() != null && item.getNameEn().toLowerCase().contains(kw));
            if (!matchesKeyword) {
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
