package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.port.MeasureFrequencyCommandPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MeasureFrequencyCommandAdapter implements MeasureFrequencyCommandPort {

    private static final String PREFIX = "MFQ";
    private static final int DIGITS = 2;

    private final MeasureFrequencyJpaRepository measureFrequencyJpaRepository;

    @Override
    public String generateNextCode() {
        int nextNum = measureFrequencyJpaRepository.findFirstByCodeStartingWithOrderByCodeDesc(PREFIX)
                .map(MeasureFrequency::getCode)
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
        measureFrequencyJpaRepository.incrementSortOrderFrom(fromInclusive);
    }

    @Override
    @Transactional
    public void shiftSortOrderFromExcept(int fromInclusive, String excludeCode) {
        measureFrequencyJpaRepository.incrementSortOrderFromExcept(fromInclusive, excludeCode);
    }

    @Override
    public List<MeasureFrequency> findAllOrderBySortOrderAsc() {
        return measureFrequencyJpaRepository.findAllOrderBySortOrderAsc();
    }

    @Override
    public MeasureFrequency save(MeasureFrequency entity) {
        return measureFrequencyJpaRepository.save(entity);
    }

    @Override
    public Optional<MeasureFrequency> findByCode(String code) {
        return measureFrequencyJpaRepository.findById(code);
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return measureFrequencyJpaRepository.existsByNameIgnoreCase(name);
    }

    @Override
    public boolean existsByNameEnIgnoreCase(String nameEn) {
        return measureFrequencyJpaRepository.existsByNameEnIgnoreCase(nameEn);
    }

    @Override
    public boolean existsByNameIgnoreCaseAndCodeNot(String name, String code) {
        return measureFrequencyJpaRepository.existsByNameIgnoreCaseAndCodeNot(name, code);
    }

    @Override
    public boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code) {
        return measureFrequencyJpaRepository.existsByNameEnIgnoreCaseAndCodeNot(nameEn, code);
    }
}
