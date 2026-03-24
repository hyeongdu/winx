package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureOwnerInfoResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerInfoUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerInfoService implements MeasureOwnerInfoUseCase {

    private final UserQueryPort userQueryPort;

    @Override
    public MeasureOwnerInfoResponse getOwnerInfo(Long measureOwnerId) {
        User user = userQueryPort.findById(measureOwnerId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "User not found: " + measureOwnerId));

        return MeasureOwnerInfoResponse.builder()
                .departmentCode(user.getDepartmentCode())
                .legalEntityCode(user.getLegalEntityCode())
                .build();
    }
}
