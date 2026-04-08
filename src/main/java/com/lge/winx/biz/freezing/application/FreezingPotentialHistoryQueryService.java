package com.lge.winx.biz.freezing.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.freezing.api.dto.res.FreezingPotentialHistoryRes;
import com.lge.winx.biz.freezing.application.port.FreezingPotentialHistoryQueryUseCase;
import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.biz.freezing.persistence.repository.FreezingPotentialRepository;
import com.lge.winx.shared.paging.PageInfo;
import com.lge.winx.shared.paging.PageRes;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FreezingPotentialHistoryQueryService implements FreezingPotentialHistoryQueryUseCase {

    private final FreezingPotentialRepository freezingPotentialRepository;
    private final FreezingPotentialDtoMapper freezingPotentialDtoMapper;

    @Override
    @Transactional(readOnly = true)
    public PageRes<List<FreezingPotentialHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId) {
        Page<FreezingPotential> pageEntity = freezingPotentialRepository.findAllHistory(pageable, nodeBusinessId);

        List<FreezingPotential> content = pageEntity.getContent();
        Map<Long, User> userByUserId = freezingPotentialDtoMapper.loadRegistererUserMap(content);
        Map<String, String> positionNameByCode = freezingPotentialDtoMapper.loadPositionNameMap();
        List<FreezingPotentialHistoryRes> dtoList = content.stream()
                .map(e -> freezingPotentialDtoMapper.toHistoryRes(e, userByUserId, positionNameByCode))
                .collect(Collectors.toList());

        PageInfo pageInfo = PageInfo.builder()
                .page(pageEntity.getNumber() + 1)
                .size(pageEntity.getSize())
                .totalElements(pageEntity.getTotalElements())
                .totalPages(pageEntity.getTotalPages())
                .build();

        return new PageRes<>(dtoList, pageInfo);
    }
}
