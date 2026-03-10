package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.domain.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountCommandPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MeasureAccountCommandAdapter implements MeasureAccountCommandPort {

    private static final String PREFIX = "AC";
    private static final int DIGITS = 4;

    private final MeasureAccountJpaRepository measureAccountJpaRepository;

    @Override
    public String generateNextCode() {
        int nextNum = measureAccountJpaRepository
                .findTop1ByCodeLikeAcExcludeOtherKpiOrderByCodeDesc(PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .map(MeasureAccount::getCode)
                .map(c -> c.length() > PREFIX.length() ? c.substring(PREFIX.length()) : "0")
                .map(s -> {
                    try {
                        return Integer.parseInt(s);
                    } catch (NumberFormatException e) {
                        return 0;
                    }
                })
                .orElse(0) + 1;
        return PREFIX + String.format("%0" + DIGITS + "d", nextNum);
    }

    @Override
    @Transactional
    public void shiftSortOrderFromIncludingOtherKpi(int fromInclusive) {
        measureAccountJpaRepository.incrementSortOrderFrom(fromInclusive);
    }

    @Override
    @Transactional
    public void shiftSortOrderFromForParent(int fromInclusive, String parentCode) {
        measureAccountJpaRepository.incrementSortOrderFromForParent(fromInclusive, parentCode);
    }

    @Override
    @Transactional
    public void shiftSortOrderFromIncludingOtherKpiExcept(int fromInclusive, String excludeCode) {
        measureAccountJpaRepository.incrementSortOrderFromExcept(fromInclusive, excludeCode);
    }

    @Override
    @Transactional
    public void shiftSortOrderFromForParentExcept(int fromInclusive, String parentCode, String excludeCode) {
        measureAccountJpaRepository.incrementSortOrderFromForParentExcept(fromInclusive, parentCode, excludeCode);
    }

    @Override
    public MeasureAccount save(MeasureAccount entity) {
        return measureAccountJpaRepository.save(entity);
    }

    @Override
    public Optional<MeasureAccount> findByCode(String code) {
        return measureAccountJpaRepository.findById(code);
    }

    @Override
    public List<MeasureAccount> findByCodeIn(List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return measureAccountJpaRepository.findAllById(codes);
    }

    @Override
    public Set<String> getSystemReservedNameAndNameEnLower(String excludeCode) {
        List<String> codes = MeasureAccountExcludedFromManagement.getCodes();
        return measureAccountJpaRepository.findAllById(codes).stream()
                .filter(e -> excludeCode == null || !excludeCode.equals(e.getCode()))
                .flatMap(e -> Stream.of(
                        e.getName() != null && !e.getName().isBlank() ? e.getName().trim().toLowerCase() : null,
                        e.getNameEn() != null && !e.getNameEn().isBlank() ? e.getNameEn().trim().toLowerCase() : null))
                .filter(s -> s != null)
                .collect(Collectors.toSet());
    }

    @Override
    public Optional<Integer> getOtherKpiSortOrder() {
        return measureAccountJpaRepository.findById(MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode())
                .map(MeasureAccount::getSortOrder);
    }

    @Override
    public List<MeasureAccount> findLevel1OrderBySortOrderAscOtherKpiLast() {
        return measureAccountJpaRepository.findLevel1OrderBySortOrderAscOtherKpiLast();
    }

    @Override
    public List<MeasureAccount> findChildrenByParentCodeOrderBySortOrderAsc(String parentCode) {
        return measureAccountJpaRepository.findChildrenByParentCodeOrderBySortOrderAsc(parentCode);
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return measureAccountJpaRepository.existsByNameIgnoreCase(name);
    }

    @Override
    public boolean existsByNameEnIgnoreCase(String nameEn) {
        return measureAccountJpaRepository.existsByNameEnIgnoreCase(nameEn);
    }

    @Override
    public boolean existsByNameIgnoreCaseAndCodeNot(String name, String code) {
        return measureAccountJpaRepository.existsByNameIgnoreCaseAndCodeNot(name, code);
    }

    @Override
    public boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code) {
        return measureAccountJpaRepository.existsByNameEnIgnoreCaseAndCodeNot(nameEn, code);
    }
}
