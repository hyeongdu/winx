package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessUpdatePort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BusinessUpdateAdapter implements BusinessUpdatePort {

    private final NodeBusinessRepository nodeBusinessRepository;

    @Override
    public Optional<NodeBusiness> findActiveBusinessById(Long businessId) {
        return nodeBusinessRepository.findByIdAndIsActiveTrue(businessId);
    }

    @Override
    public boolean existsActiveBusinessByNameAndIdNot(String businessName, Long businessId) {
        return nodeBusinessRepository.existsByNameAndIsActiveTrueAndIdNot(businessName, businessId);
    }
}
