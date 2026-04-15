package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.api.dto.req.FreezingPotentialReq;
import com.lge.winx.biz.freezing.application.port.FreezingPotentialCommandUseCase;
import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.biz.freezing.persistence.repository.FreezingPotentialRepository;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class FreezingPotentialCommandService implements FreezingPotentialCommandUseCase {

    private final FreezingPotentialRepository freezingPotentialRepository;

    @Override
    @Transactional
    public void save(FreezingPotentialReq req) {
        String currentUserId = getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        // 1. 기존 활성 데이터 모두 비활성화
        int updateCount = freezingPotentialRepository.deactivateAllActiveSettings(req.getNodeBusinessId());
        log.info("Deactivated {} active freezing potential settings.", updateCount);

        // 2. 신규 데이터 등록
        FreezingPotential newSetting = new FreezingPotential();
        newSetting.setNodeBusinessId(req.getNodeBusinessId());
        newSetting.setYear(req.getYear());
        newSetting.setMonth(req.getMonth());
        newSetting.setIsActive(true);
        newSetting.setRegId(currentUserId);
        newSetting.setRegDtm(now);

        freezingPotentialRepository.save(newSetting);
    }

    private String getCurrentUserId() {
        try {
            return ContextInfoUtil.getContextMemberNoToString();
        } catch (Exception e) {
            return "SYSTEM";
        }
    }
}
