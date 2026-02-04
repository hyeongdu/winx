package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.MeasureOwnerCandidateQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessCandidateQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerCandidateQueryService implements MeasureOwnerCandidateQueryUseCase {

    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final UserBusinessCandidateQueryPort userBusinessCandidateQueryPort;

    @Override
    public List<UserBusinessContextDto> getCandidates(Long businessId, Long userId) {
        Optional<String> roleCodeOpt = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId);
        String roleCode = roleCodeOpt.orElseThrow(() -> new CustomApiException(
                BaseErrorCode.INVALID_REQUEST,
                "roleCode not found. userId=" + userId + ", businessId=" + businessId));

        Role role = Role.fromCode(roleCode);
        if (role == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "roleCode not supported. userId=" + userId + ", businessId=" + businessId);
        }
        if (role != Role.ADMIN && role != Role.PMO) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "Only Admin/PMO can query measure owner candidates.");
        }

        /*
         * NOTE: 이전 정책(Measure Owner는 본인만 선택 가능)을 복구해야 하면 아래를 사용.
         * UserBusinessContextDto self = userBusinessContextQueryUseCase.getContext(userId, businessId);
         * return List.of(self);
         */

        return userBusinessCandidateQueryPort.findCandidates(businessId);
    }
}
