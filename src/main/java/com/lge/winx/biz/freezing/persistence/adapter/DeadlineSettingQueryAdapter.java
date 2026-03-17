package com.lge.winx.biz.freezing.persistence.adapter;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.freezing.persistence.repository.DeadlineSettingRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class DeadlineSettingQueryAdapter implements DeadlineSettingQueryPort {

    private final DeadlineSettingRepository deadlineSettingRepository;

    @Override
    public Optional<DeadlineSetting> findActiveByBusinessId(Long businessId) {
        return deadlineSettingRepository.findByIsActiveTrue(businessId)
                .stream()
                .findFirst();
    }

    @Override
    public List<DeadlineSetting> findAllActive() {
        return deadlineSettingRepository.findAllActive();
    }
}
