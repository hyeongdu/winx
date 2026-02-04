package com.lge.winx.biz.biznodes.persistence.adapter;

import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.port.BusinessCardQueryPort;
import com.lge.winx.biz.biznodes.persistence.repository.NodeBusinessRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BusinessCardQueryAdapter implements BusinessCardQueryPort {

    private final NodeBusinessRepository nodeBusinessRepository;

    @Override
    public List<NodeBusiness> findActiveBusinessesOrderByName() {
        return nodeBusinessRepository.findByIsActiveTrueOrderByNameAsc();
    }

    @Override
    public List<NodeBusiness> findActiveBusinessesByIdsOrderByName(List<Long> ids) {
        return nodeBusinessRepository.findByIdInAndIsActiveTrueOrderByNameAsc(ids);
    }

    @Override
    public List<NodeBusiness> findActiveVisibleBusinessesOrderByName() {
        return nodeBusinessRepository.findByIsActiveTrueAndIsHiddenFalseOrderByNameAsc();
    }

    @Override
    public List<NodeBusiness> findActiveVisibleBusinessesByIdsOrderByName(List<Long> ids) {
        return nodeBusinessRepository.findByIdInAndIsActiveTrueAndIsHiddenFalseOrderByNameAsc(ids);
    }
}
