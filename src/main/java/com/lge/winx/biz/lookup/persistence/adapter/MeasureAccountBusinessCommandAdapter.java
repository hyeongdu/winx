package com.lge.winx.biz.lookup.persistence.adapter;

import com.lge.winx.biz.lookup.persistence.entity.MeasureAccountBusiness;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountBusinessCommandPort;
import com.lge.winx.biz.lookup.persistence.repository.MeasureAccountBusinessJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureAccountBusinessCommandAdapter implements MeasureAccountBusinessCommandPort {

    private final MeasureAccountBusinessJpaRepository measureAccountBusinessJpaRepository;

    @Override
    public Optional<MeasureAccountBusiness> findByMeasureAccountCodeAndNodeBusinessId(String code, Long nodeBusinessId) {
        return measureAccountBusinessJpaRepository.findByMeasureAccountCodeAndNodeBusinessId(code, nodeBusinessId);
    }

    @Override
    public MeasureAccountBusiness save(MeasureAccountBusiness entity) {
        return measureAccountBusinessJpaRepository.save(entity);
    }
}
