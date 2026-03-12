package com.lge.winx.biz.freezing.persistence.adapter;

import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.biz.freezing.persistence.port.FreezingPotentialQueryPort;
import com.lge.winx.biz.freezing.persistence.repository.FreezingPotentialRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class FreezingPotentialQueryAdapter implements FreezingPotentialQueryPort {

    private final FreezingPotentialRepository freezingPotentialRepository;

    @Override
    public Optional<FreezingPotential> findActiveByBusinessId(Long businessId) {
        return freezingPotentialRepository.findByIsActiveTrue(businessId)
                .stream()
                .findFirst();
    }
}
