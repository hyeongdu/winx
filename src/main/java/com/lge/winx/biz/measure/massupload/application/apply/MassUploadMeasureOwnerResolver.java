package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Mass Upload Measure 시트의 Owner 셀 — 숫자 ID 또는 이메일로 사용자 ID 해석.
 */
@Component
@RequiredArgsConstructor
public class MassUploadMeasureOwnerResolver {

    private final UserQueryPort userQueryPort;

    /**
     * @param raw 셀 원문. 빈 값이면 {@code null}, 매칭 실패 시 {@code null}.
     */
    public Long resolveMeasureOwnerId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        Long byId = MassUploadApplyCellSupport.parseLong(trimmed);
        if (byId != null) {
            return byId;
        }
        return userQueryPort.findByEmail(trimmed)
                .map(User::getIfUserId)
                .orElse(null);
    }
}
