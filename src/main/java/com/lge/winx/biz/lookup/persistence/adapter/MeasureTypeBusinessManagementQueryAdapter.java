package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.application.dto.BusinessManagementListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.entity.MeasureTypeBusiness;
import com.lge.winx.biz.lookup.persistence.entity.QMeasureType;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeBusinessManagementQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeBusinessJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeJpaRepository;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.core.types.dsl.Expressions;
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
public class MeasureTypeBusinessManagementQueryAdapter implements MeasureTypeBusinessManagementQueryPort {

    private static final QMeasureType q = QMeasureType.measureType;

    private final MeasureTypeJpaRepository measureTypeJpaRepository;
    private final MeasureTypeBusinessJpaRepository measureTypeBusinessJpaRepository;

    @Override
    public Page<MeasureType> findMeasureTypeForManagementByBusiness(BusinessManagementListFilter filter, Pageable pageable) {
        // 마스터 테이블 전체 조회
        List<MeasureType> allMaster = measureTypeJpaRepository.findAllOrderBySortOrderAsc();
        
        // 해당 사업의 비즈니스 설정 조회
        Map<String, Boolean> businessActiveMap = measureTypeBusinessJpaRepository
                .findByNodeBusinessId(filter.getNodeBusinessId())
                .stream()
                .collect(Collectors.toMap(
                        MeasureTypeBusiness::getMeasureTypeCode,
                        MeasureTypeBusiness::getIsActive));

        // Fallback 적용: 비즈니스 행 있으면 그 값, 없으면 마스터 is_active
        List<MeasureType> withEffectiveActive = allMaster.stream()
                .map(master -> {
                    Boolean effectiveActive = businessActiveMap.getOrDefault(
                            master.getCode(),
                            master.getIsActive());
                    // effective is_active를 임시로 설정하기 위해 복사본 생성
                    MeasureType result = new MeasureType();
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
        List<MeasureType> pageContent = start < withEffectiveActive.size()
                ? withEffectiveActive.subList(start, end)
                : List.of();

        return new PageImpl<>(pageContent, pageable, withEffectiveActive.size());
    }

    private static boolean predicate(BusinessManagementListFilter filter, MeasureType item) {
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
