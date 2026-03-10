package com.lge.winx.biz.freezing.application;

import com.lge.winx.biz.freezing.api.dto.response.FreezingOverallResponse;
import com.lge.winx.biz.freezing.application.port.ActiveFreezingQueryUseCase;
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
public class ActiveFreezingQueryService implements ActiveFreezingQueryUseCase {

    private final FreezingOverallRepository freezingOverallRepository;

    @Override
    public FreezingOverallResponse getActiveFreezingOverall(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        LocalDateTime now = AppClock.nowDateTime();

        FreezingOverallResponse response = new FreezingOverallResponse();

        freezingOverallRepository.findActiveFreezingOverall(businessId, now)
                .ifPresent(freezingOverall -> {
                    response.setStartDate(freezingOverall.getStartDate());
                    response.setEndDate(freezingOverall.getEndDate());
                });

        return response;
    }
}
