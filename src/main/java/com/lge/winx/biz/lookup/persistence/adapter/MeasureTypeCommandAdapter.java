package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeCommandPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MeasureTypeCommandAdapter implements MeasureTypeCommandPort {

    private static final String PREFIX = "MT";
    private static final int DIGITS = 4;

    private final MeasureTypeJpaRepository measureTypeJpaRepository;

    @Override
    public String generateNextCode() {
        int nextNum = measureTypeJpaRepository.findFirstByCodeStartingWithOrderByCodeDesc(PREFIX)
                .map(MeasureType::getCode)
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
        measureTypeJpaRepository.incrementSortOrderFrom(fromInclusive);
    }

    @Override
    @Transactional
    public void shiftSortOrderFromExcept(int fromInclusive, String excludeCode) {
        measureTypeJpaRepository.incrementSortOrderFromExcept(fromInclusive, excludeCode);
    }

    @Override
    public List<MeasureType> findAllOrderBySortOrderAsc() {
        return measureTypeJpaRepository.findAllOrderBySortOrderAsc();
    }

    @Override
    public MeasureType save(MeasureType entity) {
        return measureTypeJpaRepository.save(entity);
    }

    @Override
    public Optional<MeasureType> findByCode(String code) {
        return measureTypeJpaRepository.findById(code);
    }

    @Override
    public boolean existsByNameIgnoreCase(String name) {
        return measureTypeJpaRepository.existsByNameIgnoreCase(name);
    }

    @Override
    public boolean existsByNameEnIgnoreCase(String nameEn) {
        return measureTypeJpaRepository.existsByNameEnIgnoreCase(nameEn);
    }

    @Override
    public boolean existsByNameIgnoreCaseAndCodeNot(String name, String code) {
        return measureTypeJpaRepository.existsByNameIgnoreCaseAndCodeNot(name, code);
    }

    @Override
    public boolean existsByNameEnIgnoreCaseAndCodeNot(String nameEn, String code) {
        return measureTypeJpaRepository.existsByNameEnIgnoreCaseAndCodeNot(nameEn, code);
    }
}
