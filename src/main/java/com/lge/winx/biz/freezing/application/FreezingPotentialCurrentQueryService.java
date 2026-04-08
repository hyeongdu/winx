package com.lge.winx.biz.freezing.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.freezing.api.dto.res.FreezingPotentialHistoryRes;
import com.lge.winx.biz.freezing.application.port.FreezingPotentialCurrentQueryUseCase;
import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.biz.freezing.persistence.repository.FreezingPotentialRepository;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FreezingPotentialCurrentQueryService implements FreezingPotentialCurrentQueryUseCase {

    private final FreezingPotentialRepository freezingPotentialRepository;
    private final FreezingPotentialDtoMapper freezingPotentialDtoMapper;

    @Override
    @Transactional(readOnly = true)
    public FreezingPotentialHistoryRes getCurrent(Long nodeBusinessId) {
        List<FreezingPotential> activeSettings = freezingPotentialRepository.findByIsActiveTrue(nodeBusinessId);
        if (activeSettings.isEmpty()) {
            return null;
        }
        FreezingPotential entity = activeSettings.get(0);
        Map<Long, User> userByUserId = freezingPotentialDtoMapper.loadRegistererUserMap(List.of(entity));
        Map<String, String> positionNameByCode = freezingPotentialDtoMapper.loadPositionNameMap();
        return freezingPotentialDtoMapper.toHistoryRes(entity, userByUserId, positionNameByCode);
    }
}
