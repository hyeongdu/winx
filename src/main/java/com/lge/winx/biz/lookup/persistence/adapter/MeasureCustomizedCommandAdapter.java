package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.port.MeasureCustomizedCommandPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureCustomizedJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MeasureCustomizedCommandAdapter implements MeasureCustomizedCommandPort {

    private static final String PREFIX = "MCZ";
    private static final int DIGITS = 2;

    private final MeasureCustomizedJpaRepository measureCustomizedJpaRepository;

    @Override
    public String generateNextCode() {
        int nextNum = measureCustomizedJpaRepository.findFirstByCodeStartingWithOrderByCodeDesc(PREFIX)
                .map(MeasureCustomized::getCode)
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
    public void shiftSortOrderFrom(int fromInclusive) {
        measureCustomizedJpaRepository.incrementSortOrderFrom(fromInclusive);
    }

    @Override
    @Transactional
    public void shiftSortOrderFromExcept(int fromInclusive, String excludeCode) {
        measureCustomizedJpaRepository.incrementSortOrderFromExcept(fromInclusive, excludeCode);
    }

    @Override
    public List<MeasureCustomized> findAllOrderBySortOrderAsc() {
        return measureCustomizedJpaRepository.findAllOrderBySortOrderAsc();
    }

    @Override
    public MeasureCustomized save(MeasureCustomized entity) {
        return measureCustomizedJpaRepository.save(entity);
    }

    @Override
    public Optional<MeasureCustomized> findByCode(String code) {
        return measureCustomizedJpaRepository.findById(code);
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return measureCustomizedJpaRepository.existsByNameIgnoreCase(name);
    }

    @Override
    public boolean existsByNameIgnoreCaseAndCodeNot(String name, String code) {
        return measureCustomizedJpaRepository.existsByNameIgnoreCaseAndCodeNot(name, code);
    }
}
