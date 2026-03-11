package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureTypeBusiness;
import com.lge.winx.biz.lookup.persistence.port.MeasureTypeBusinessCommandPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureTypeBusinessJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureTypeBusinessCommandAdapter implements MeasureTypeBusinessCommandPort {

    private final MeasureTypeBusinessJpaRepository measureTypeBusinessJpaRepository;

    @Override
    public Optional<MeasureTypeBusiness> findByMeasureTypeCodeAndNodeBusinessId(String code, Long nodeBusinessId) {
        return measureTypeBusinessJpaRepository.findByMeasureTypeCodeAndNodeBusinessId(code, nodeBusinessId);
    }

    @Override
    public MeasureTypeBusiness save(MeasureTypeBusiness entity) {
        return measureTypeBusinessJpaRepository.save(entity);
    }
}
