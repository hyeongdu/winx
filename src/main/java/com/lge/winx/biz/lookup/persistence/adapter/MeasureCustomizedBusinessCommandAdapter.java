package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomizedBusiness;
import com.lge.winx.biz.lookup.persistence.port.MeasureCustomizedBusinessCommandPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureCustomizedBusinessJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureCustomizedBusinessCommandAdapter implements MeasureCustomizedBusinessCommandPort {

    private final MeasureCustomizedBusinessJpaRepository measureCustomizedBusinessJpaRepository;

    @Override
    public Optional<MeasureCustomizedBusiness> findByMeasureCustomizedCodeAndNodeBusinessId(String code, Long nodeBusinessId) {
        return measureCustomizedBusinessJpaRepository.findByMeasureCustomizedCodeAndNodeBusinessId(code, nodeBusinessId);
    }

    @Override
    public MeasureCustomizedBusiness save(MeasureCustomizedBusiness entity) {
        return measureCustomizedBusinessJpaRepository.save(entity);
    }
}
