package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasurePeriod;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureCustomizedJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasurePeriodJpaRepository;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeJpaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class LookUpCodeQueryAdapter implements LookUpCodeQueryPort {

    private final MeasureTypeJpaRepository measureTypeJpaRepository;
    private final MeasureFrequencyJpaRepository measureFrequencyJpaRepository;
    private final MeasureCustomizedJpaRepository measureCustomizedJpaRepository;
    private final MeasureAccountJpaRepository measureAccountJpaRepository;
    private final MeasurePeriodJpaRepository measurePeriodJpaRepository;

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
    public List<MeasurePeriod> getActiveMeasurePeriod() {
        return measurePeriodJpaRepository.findByIsActiveTrueOrderByYearAsc();
    }
}
