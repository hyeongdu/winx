package com.lge.winx.biz.freezing.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.freezing.api.dto.res.FreezingPotentialHistoryRes;
import com.lge.winx.biz.freezing.application.port.FreezingPotentialQueryUseCase;
import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.biz.freezing.persistence.repository.FreezingPotentialRepository;
import com.lge.winx.shared.paging.PageInfo;
import com.lge.winx.shared.paging.PageRes;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FreezingPotentialQueryService implements FreezingPotentialQueryUseCase {

    private final FreezingPotentialRepository freezingPotentialRepository;
    private final UserQueryPort userQueryPort;

    @Override
    @Transactional(readOnly = true)
    public PageRes<List<FreezingPotentialHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId) {
        Page<FreezingPotential> pageEntity = freezingPotentialRepository.findAllHistory(pageable, nodeBusinessId);

        List<FreezingPotentialHistoryRes> dtoList = pageEntity.getContent().stream()
                .map(this::convertToResDto)
                .collect(Collectors.toList());

        PageInfo pageInfo = PageInfo.builder()
                .page(pageEntity.getNumber() + 1)
                .size(pageEntity.getSize())
                .totalElements(pageEntity.getTotalElements())
                .totalPages(pageEntity.getTotalPages())
                .build();

        return new PageRes<>(dtoList, pageInfo);
    }

    private FreezingPotentialHistoryRes convertToResDto(FreezingPotential entity) {
        String registererName = userQueryPort.findByUserCode(entity.getRegId())
                .map(User::getName)
                .orElse("알수없음");

        return FreezingPotentialHistoryRes.builder()
                .id(entity.getId())
                .year(entity.getYear())
                .month(entity.getMonth())
                .registeredDate(entity.getRegDtm())
                .registererName(registererName)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public FreezingPotentialHistoryRes getCurrent(Long nodeBusinessId) {
        List<FreezingPotential> activeSettings = freezingPotentialRepository.findByIsActiveTrue(nodeBusinessId);
        if (activeSettings.isEmpty()) {
            return null;
        }
        return convertToResDto(activeSettings.get(0));
    }
}
