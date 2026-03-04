package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.api.dto.req.DeadlineSettingAutoReq;
import com.lge.winx.biz.freezing.api.dto.req.DeadlineSettingManualReq;
import com.lge.winx.biz.freezing.application.port.DeadlineSettingCommandUseCase;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.repository.DeadlineSettingRepository;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeadlineSettingCommandService implements DeadlineSettingCommandUseCase {

    private final DeadlineSettingRepository deadlineSettingRepository;

    @Override
    @Transactional
    public void saveAutomatic(DeadlineSettingAutoReq req) {
        String currentUserId = getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        int updateCount = deadlineSettingRepository.deactivateAllActiveSettings();
        log.info("Deactivated {} active deadline settings for new AUTO setting.", updateCount);

        DeadlineSetting newSetting = new DeadlineSetting();
        newSetting.setNodeBusinessId(req.getNodeBusinessId());
        newSetting.setIsMonthlyRepeat(true);
        newSetting.setYear(null);
        newSetting.setMonth(null);
        newSetting.setDay(req.getDeadlineDay());
        newSetting.setTime(java.time.LocalTime.parse(req.getDeadlineTime()));

        newSetting.setIsActive(true);
        newSetting.setRegId(currentUserId);
        newSetting.setRegDtm(now);
        newSetting.setUpdId(currentUserId);
        newSetting.setUpdDtm(now);

        deadlineSettingRepository.save(newSetting);
    }

    @Override
    @Transactional
    public void saveManual(DeadlineSettingManualReq req) {
        String currentUserId = getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        Integer yearInt = Integer.parseInt(req.getYear());
        Integer monthInt = Integer.parseInt(req.getMonth());

        int updateCount = deadlineSettingRepository.deactivateActiveSettingsByYearAndMonth(yearInt, monthInt,
                req.getNodeBusinessId());
        log.info("Deactivated {} active deadline settings for year {}, month {} for new MANUAL setting.", updateCount,
                req.getYear(), req.getMonth());

        DeadlineSetting newSetting = new DeadlineSetting();
        newSetting.setNodeBusinessId(req.getNodeBusinessId());
        newSetting.setIsMonthlyRepeat(false);

        newSetting.setYear(yearInt);
        newSetting.setMonth(monthInt);
        newSetting.setDay(req.getDeadlineDatetime().getDayOfMonth());
        newSetting.setTime(req.getDeadlineDatetime().toLocalTime());

        newSetting.setIsActive(true);
        newSetting.setRegId(currentUserId);
        newSetting.setRegDtm(now);
        newSetting.setUpdId(currentUserId);
        newSetting.setUpdDtm(now);

        deadlineSettingRepository.save(newSetting);
    }

    private String getCurrentUserId() {
        try {
            return ContextInfoUtil.getContextMemberNoToString();
        } catch (Exception e) {
            return "SYSTEM";
        }
    }
}
