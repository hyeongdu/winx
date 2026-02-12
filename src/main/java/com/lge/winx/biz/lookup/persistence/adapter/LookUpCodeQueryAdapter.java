package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureCustomizedJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeJpaRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LookUpCodeQueryAdapter implements LookUpCodeQueryPort {

    private final MeasureTypeJpaRepository measureTypeJpaRepository;
    private final MeasureFrequencyJpaRepository measureFrequencyJpaRepository;
    private final MeasureCustomizedJpaRepository measureCustomizedJpaRepository;
    private final MeasureAccountJpaRepository measureAccountJpaRepository;

    @Override
    public List<MeasureType> getActiveMeasureType() {
        return measureTypeJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureFrequency> getActiveMeasureFrequency() {
        return measureFrequencyJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureCustomized> getActiveMeasureCustomized() {
        return measureCustomizedJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureAccount> getActiveMeasureAccount() {
        return measureAccountJpaRepository.findByIsActiveTrueOrderBySortOrderAsc();
    }

    @Override
    public List<MeasureAccount> getMeasureAccountByIsActive(Boolean isActive) {
        if (isActive == null) {
            return measureAccountJpaRepository.findAll(Sort.by("sortOrder"));
        }
        return isActive
                ? measureAccountJpaRepository.findByIsActiveTrueOrderBySortOrderAsc()
                : measureAccountJpaRepository.findByIsActiveFalseOrderBySortOrderAsc();
    }

    @Override
    public Optional<MeasureType> findMeasureTypeByCode(String code) {
        return measureTypeJpaRepository.findById(code);
    }

    @Override
    public Optional<MeasureFrequency> findMeasureFrequencyByCode(String code) {
        return measureFrequencyJpaRepository.findById(code);
    }

    @Override
    public Optional<MeasureCustomized> findMeasureCustomizedByCode(String code) {
        return measureCustomizedJpaRepository.findById(code);
    }

    @Override
    public Optional<MeasureAccount> findMeasureAccountByCode(String code) {
        return measureAccountJpaRepository.findById(code);
    }
}
