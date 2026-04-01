package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.api.dto.res.FreezingOverallHistoryRes;
import com.lge.winx.biz.freezing.application.port.FreezingOverallQueryUseCase;
import com.lge.winx.biz.freezing.application.type.FreezingOverallStatus;
import com.lge.winx.biz.freezing.persistence.entity.FreezingOverall;
import com.lge.winx.biz.freezing.persistence.repository.FreezingOverallRepository;
import com.lge.winx.shared.paging.PageInfo;
import com.lge.winx.shared.paging.PageRes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FreezingOverallQueryService implements FreezingOverallQueryUseCase {

    private final FreezingOverallRepository freezingOverallRepository;
    private final UserNameByNumericIdMapLoader userNameByNumericIdMapLoader;

    @Override
    @Transactional(readOnly = true)
    public PageRes<List<FreezingOverallHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId) {
        Page<FreezingOverall> pageEntity = freezingOverallRepository
                .findAllByNodeBusinessIdOrderByIdDesc(nodeBusinessId, pageable);

        List<FreezingOverall> content = pageEntity.getContent();
        LocalDateTime now = LocalDateTime.now();
        Map<Long, String> updaterNameByUserId = userNameByNumericIdMapLoader.loadMap(collectUpdaterRawIds(content));

        List<FreezingOverallHistoryRes> dtoList = content.stream()
                .map(e -> convertToResDto(e, updaterNameByUserId, now))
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
                .map(entity -> {
                    LocalDateTime now = LocalDateTime.now();
                    Map<Long, String> updaterNameByUserId =
                            userNameByNumericIdMapLoader.loadMap(collectUpdaterRawIds(List.of(entity)));
                    return convertToResDto(entity, updaterNameByUserId, now);
                })
                .orElse(null);
    }

    private static Set<String> collectUpdaterRawIds(List<FreezingOverall> entities) {
        Set<String> raw = new HashSet<>();
        for (FreezingOverall entity : entities) {
            String idStr = entity.getUpdId() != null ? entity.getUpdId() : entity.getRegId();
            if (idStr != null && !idStr.isBlank()) {
                raw.add(idStr.trim());
            }
        }
        return raw;
    }

    private static FreezingOverallHistoryRes convertToResDto(
            FreezingOverall entity, Map<Long, String> updaterNameByUserId, LocalDateTime now) {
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

        String pausedStatus = null;
        if (isPaused && entity.getPausedDtm() != null) {
            pausedStatus = entity.getPausedDtm().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        }

        String rawUserKey = entity.getUpdId() != null ? entity.getUpdId() : entity.getRegId();
        String updaterName = UserNameByNumericIdMapLoader.tryParseUserId(rawUserKey)
                .map(id -> {
                    String n = updaterNameByUserId.get(id);
                    return (n == null || n.isBlank()) ? "" : n;
                })
                .orElse("");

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
