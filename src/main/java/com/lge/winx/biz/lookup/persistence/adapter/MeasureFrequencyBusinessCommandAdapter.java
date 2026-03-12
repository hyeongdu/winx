package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequencyBusiness;
import com.lge.winx.biz.lookup.persistence.port.MeasureFrequencyBusinessCommandPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureFrequencyBusinessJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureFrequencyBusinessCommandAdapter implements MeasureFrequencyBusinessCommandPort {

    private final MeasureFrequencyBusinessJpaRepository measureFrequencyBusinessJpaRepository;

    @Override
    public Optional<MeasureFrequencyBusiness> findByMeasureFrequencyCodeAndNodeBusinessId(String code, Long nodeBusinessId) {
        return measureFrequencyBusinessJpaRepository.findByMeasureFrequencyCodeAndNodeBusinessId(code, nodeBusinessId);
    }

    @Override
    public MeasureFrequencyBusiness save(MeasureFrequencyBusiness entity) {
        return measureFrequencyBusinessJpaRepository.save(entity);
    }
}
