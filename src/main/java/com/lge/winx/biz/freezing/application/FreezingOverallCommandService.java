package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.api.dto.req.FreezingOverallCreateReq;
import com.lge.winx.biz.freezing.api.dto.req.FreezingOverallUpdateTimesReq;
import com.lge.winx.biz.freezing.application.port.FreezingOverallCommandUseCase;
import com.lge.winx.biz.freezing.persistence.entity.FreezingOverall;
import com.lge.winx.biz.freezing.persistence.repository.FreezingOverallRepository;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class FreezingOverallCommandService implements FreezingOverallCommandUseCase {

    private final FreezingOverallRepository freezingOverallRepository;

    @Override
    @Transactional
    public void createFreezingOverall(FreezingOverallCreateReq req) {
        String currentUserId = getCurrentUserId();
        LocalDateTime now = LocalDateTime.now();

        FreezingOverall newSetting = new FreezingOverall();
        newSetting.setNodeBusinessId(req.getNodeBusinessId());
        newSetting.setIsActive(true);
        newSetting.setIsPaused(false);
        newSetting.setStartDate(req.getStartDate());
        newSetting.setEndDate(req.getEndDate());

        newSetting.setRegId(currentUserId);
        newSetting.setRegDtm(now);
        newSetting.setUpdId(currentUserId);
        newSetting.setUpdDtm(now);

        freezingOverallRepository.save(newSetting);
    }

    @Override
    @Transactional
    public void updateTimes(Long id, FreezingOverallUpdateTimesReq req) {
        FreezingOverall entity = getEntity(id, req.getNodeBusinessId());

        entity.setStartDate(req.getStartDate());
        entity.setEndDate(req.getEndDate());

        entity.setUpdId(getCurrentUserId());
        entity.setUpdDtm(LocalDateTime.now());
    }

    @Override
    @Transactional
    public void pause(Long id, Long nodeBusinessId) {
        FreezingOverall entity = getEntity(id, nodeBusinessId);

        entity.setIsPaused(true);
        entity.setPausedDtm(LocalDateTime.now());
        entity.setPausedRequesterId(getCurrentUserIdAsLong());

        entity.setUpdId(getCurrentUserId());
        entity.setUpdDtm(LocalDateTime.now());
    }

    @Override
    @Transactional
    public void resume(Long id, Long nodeBusinessId) {
        FreezingOverall entity = getEntity(id, nodeBusinessId);

        entity.setIsPaused(false);
        entity.setPausedDtm(null);
        entity.setPausedRequesterId(null);

        entity.setUpdId(getCurrentUserId());
        entity.setUpdDtm(LocalDateTime.now());
    }

    @Override
    @Transactional
    public void terminate(Long id, Long nodeBusinessId) {
        FreezingOverall entity = getEntity(id, nodeBusinessId);

        entity.setEndDate(LocalDateTime.now());

        entity.setUpdId(getCurrentUserId());
        entity.setUpdDtm(LocalDateTime.now());
    }

    private FreezingOverall getEntity(Long id, Long nodeBusinessId) {
        return freezingOverallRepository.findById(id)
                .filter(entity -> entity.getNodeBusinessId() != null
                        && entity.getNodeBusinessId().equals(nodeBusinessId))
                .orElseThrow(() -> new IllegalArgumentException(
                        "해당 FreezingOverall 설정을 찾을 수 없거나 접근 권한이 없습니다. (id: " + id + ")"));
    }

    private String getCurrentUserId() {
        try {
            return ContextInfoUtil.getContextMemberNoToString();
        } catch (Exception e) {
            return "SYSTEM";
        }
    }

    private Long getCurrentUserIdAsLong() {
        try {
            return ContextInfoUtil.getContextMemberNoToLong();
        } catch (Exception e) {
            return null;
        }
    }
}
