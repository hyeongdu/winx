package com.lge.winx.biz.freezing.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.freezing.api.dto.res.FreezingOverallHistoryRes;
import com.lge.winx.biz.freezing.application.port.FreezingOverallQueryUseCase;
import com.lge.winx.biz.freezing.persistence.entity.FreezingOverall;
import com.lge.winx.biz.freezing.persistence.repository.FreezingOverallRepository;
import com.lge.winx.shared.paging.PageInfo;
import com.lge.winx.shared.paging.PageRes;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import com.lge.winx.biz.freezing.application.type.FreezingOverallStatus;

@Service
@RequiredArgsConstructor
public class FreezingOverallQueryService implements FreezingOverallQueryUseCase {

    private final FreezingOverallRepository freezingOverallRepository;
    private final UserQueryPort userQueryPort;

    @Override
    @Transactional(readOnly = true)
    public PageRes<List<FreezingOverallHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId) {
        Page<FreezingOverall> pageEntity = freezingOverallRepository
                .findAllByNodeBusinessIdOrderByIdDesc(nodeBusinessId, pageable);

        List<FreezingOverallHistoryRes> dtoList = pageEntity.getContent().stream()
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

    @Override
    @Transactional(readOnly = true)
    public FreezingOverallHistoryRes getCurrent(Long nodeBusinessId) {
        return freezingOverallRepository.findTopByNodeBusinessIdOrderByIdDesc(nodeBusinessId)
                .map(this::convertToResDto)
                .orElse(null);
    }

    private FreezingOverallHistoryRes convertToResDto(FreezingOverall entity) {
        LocalDateTime now = LocalDateTime.now();
        String status;
        boolean canEdit = false;
        boolean canPauseOrResume = false;
        boolean canTerminate = false;
        boolean isPaused = Boolean.TRUE.equals(entity.getIsPaused());

        if (now.isBefore(entity.getStartDate())) {
            status = FreezingOverallStatus.SCHEDULED.name();
            canEdit = true;
        } else if (now.isAfter(entity.getEndDate()) || now.isEqual(entity.getEndDate())) {
            status = FreezingOverallStatus.TERMINATED.name();
        } else {
            status = isPaused
                    ? FreezingOverallStatus.PAUSED.name()
                    : FreezingOverallStatus.IN_PROGRESS.name();
            canEdit = true;
            canPauseOrResume = true;
            canTerminate = true;
        }

        String pausedStatus = "아니오";
        if (isPaused && entity.getPausedDtm() != null) {
            pausedStatus = entity.getPausedDtm().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }

        String userCode = entity.getUpdId() != null ? entity.getUpdId() : entity.getRegId();
        String updaterName = userQueryPort.findByUserCode(userCode).map(User::getName).orElse("알수없음");

        return FreezingOverallHistoryRes.builder()
                .id(entity.getId())
                .status(status)
                .startDate(entity.getStartDate())
                .endDate(entity.getEndDate())
                .pausedStatus(pausedStatus)
                .updatedDate(entity.getUpdDtm() != null ? entity.getUpdDtm() : entity.getRegDtm())
                .updaterName(updaterName)
                .canEdit(canEdit)
                .canPauseOrResume(canPauseOrResume)
                .canTerminate(canTerminate)
                .isPaused(isPaused)
                .build();
    }
}
