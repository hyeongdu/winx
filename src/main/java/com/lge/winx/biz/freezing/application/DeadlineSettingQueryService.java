package com.lge.winx.biz.freezing.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.freezing.api.dto.res.DeadlineSettingHistoryRes;
import com.lge.winx.biz.freezing.application.port.DeadlineSettingQueryUseCase;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting.SettingType;
import com.lge.winx.biz.freezing.persistence.repository.DeadlineSettingRepository;
import com.lge.winx.shared.paging.PageInfo;
import com.lge.winx.shared.paging.PageRes;
import java.time.format.DateTimeFormatter;
import java.util.List;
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
        private final UserQueryPort userQueryPort;

        @Override
        @Transactional(readOnly = true)
        public PageRes<List<DeadlineSettingHistoryRes>> getHistory(Pageable pageable, Long nodeBusinessId) {
                Page<DeadlineSetting> pageEntity = deadlineSettingRepository.findAllHistory(pageable, nodeBusinessId);

                List<DeadlineSettingHistoryRes> dtoList = pageEntity.getContent().stream()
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

        private DeadlineSettingHistoryRes convertToResDto(DeadlineSetting entity) {
                String registererName = userQueryPort.findByUserCode(entity.getRegId()).map(User::getName).orElse("알수없음");
                String statusDisplay = Boolean.TRUE.equals(entity.getIsActive()) ? "활성" : "종료";
                String deadlineDisplay = "";

                SettingType type = Boolean.TRUE.equals(entity.getIsMonthlyRepeat()) ? SettingType.AUTO
                                : SettingType.MANUAL;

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
                // TODO: Active setting needs to be refined by nodeBusinessId possibly. But
                // let's check findByIsActiveTrue usage. Wait, findByIsActiveTrue does *not*
                // accept nodeBusinessId yet. It probably should to support per-node active
                // settings.
                // Will update that right after.
                List<DeadlineSetting> activeSettings = deadlineSettingRepository.findByIsActiveTrue(nodeBusinessId);
                if (activeSettings.isEmpty()) {
                        return null;
                }
                // 활성화된 데이터가 1개여야 하지만 혹시 방어 코드로 첫 번째 반환
                return convertToResDto(activeSettings.get(0));
        }
}
