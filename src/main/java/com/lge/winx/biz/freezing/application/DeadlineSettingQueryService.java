package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.api.dto.res.DeadlineSettingHistoryRes;
import com.lge.winx.biz.freezing.application.port.DeadlineSettingQueryUseCase;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting.SettingType;
import com.lge.winx.biz.freezing.persistence.repository.DeadlineSettingRepository;
import com.lge.winx.shared.paging.PageInfo;
import com.lge.winx.shared.paging.PageRes;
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
public class DeadlineSettingQueryService implements DeadlineSettingQueryUseCase {

    private final DeadlineSettingRepository deadlineSettingRepository;
    private final UserNameByNumericIdMapLoader userNameByNumericIdMapLoader;

    @Override
    @Transactional(readOnly = true)
    public PageRes<List<DeadlineSettingHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId) {
        Page<DeadlineSetting> pageEntity = deadlineSettingRepository.findAllHistory(pageable, nodeBusinessId);

        List<DeadlineSetting> content = pageEntity.getContent();
        Map<Long, String> registererNameByUserId = userNameByNumericIdMapLoader.loadMap(collectRegIds(content));
        List<DeadlineSettingHistoryRes> dtoList = content.stream()
                .map(e -> convertToResDto(e, registererNameByUserId))
                .collect(Collectors.toList());

        PageInfo pageInfo = PageInfo.builder()
                .page(pageEntity.getNumber() + 1)
                .size(pageEntity.getSize())
                .totalElements(pageEntity.getTotalElements())
                .totalPages(pageEntity.getTotalPages())
                .build();

        return new PageRes<>(dtoList, pageInfo);
    }

    private static Set<String> collectRegIds(List<DeadlineSetting> entities) {
        Set<String> raw = new HashSet<>();
        for (DeadlineSetting entity : entities) {
            if (entity.getRegId() != null && !entity.getRegId().isBlank()) {
                raw.add(entity.getRegId().trim());
            }
        }
        return raw;
    }

    private static DeadlineSettingHistoryRes convertToResDto(
            DeadlineSetting entity, Map<Long, String> registererNameByUserId) {
        String registererName = UserNameByNumericIdMapLoader.tryParseUserId(entity.getRegId())
                .map(id -> {
                    String n = registererNameByUserId.get(id);
                    return (n == null || n.isBlank()) ? "알수없음" : n;
                })
                .orElse("알수없음");

        String statusDisplay = Boolean.TRUE.equals(entity.getIsActive()) ? "활성" : "종료";
        String deadlineDisplay = "";

        SettingType type = Boolean.TRUE.equals(entity.getIsMonthlyRepeat()) ? SettingType.AUTO : SettingType.MANUAL;

        if (type == SettingType.MANUAL && entity.getYear() != null && entity.getMonth() != null
                && entity.getDay() != null && entity.getTime() != null) {
            deadlineDisplay = String.format("%04d-%02d-%02d %s", entity.getYear(), entity.getMonth(),
                    entity.getDay(),
                    entity.getTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        } else if (type == SettingType.AUTO && entity.getDay() != null && entity.getTime() != null) {
            deadlineDisplay = String.format("매월 %d일 %s", entity.getDay(),
                    entity.getTime().format(DateTimeFormatter.ofPattern("HH:mm")));
        }

        return DeadlineSettingHistoryRes.builder()
                .id(entity.getId())
                .deadlineDisplay(deadlineDisplay)
                .settingType(type)
                .status(statusDisplay)
                .registeredDate(entity.getRegDtm())
                .registererName(registererName)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public DeadlineSettingHistoryRes getCurrent(Long nodeBusinessId) {
        List<DeadlineSetting> activeSettings = deadlineSettingRepository.findByIsActiveTrue(nodeBusinessId);
        if (activeSettings.isEmpty()) {
            return null;
        }
        DeadlineSetting entity = activeSettings.get(0);
        Map<Long, String> registererNameByUserId =
                userNameByNumericIdMapLoader.loadMap(collectRegIds(List.of(entity)));
        return convertToResDto(entity, registererNameByUserId);
    }
}
