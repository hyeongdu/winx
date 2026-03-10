package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.application.port.FreezingActiveCheckUseCase;
import com.lge.winx.biz.freezing.persistence.repository.FreezingOverallRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FreezingActiveCheckService implements FreezingActiveCheckUseCase {

    private final FreezingOverallRepository freezingOverallRepository;

    @Override
    public boolean isFreezingActive(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        LocalDateTime now = AppClock.nowDateTime();

        return freezingOverallRepository.findActiveFreezingOverall(businessId, now).isPresent();
    }
}
