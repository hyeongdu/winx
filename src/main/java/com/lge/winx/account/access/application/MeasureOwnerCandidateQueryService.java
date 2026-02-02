package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.MeasureOwnerCandidateQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessContextQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessCandidateQueryPort;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeOwnerContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureOwnerCandidateQueryService implements MeasureOwnerCandidateQueryUseCase {

    private static final String ROLE_BOARD_COACH = "01";
    private static final String ROLE_MEASURE_OWNER = "02";

    private final InitiativeContextQueryUseCase initiativeContextQueryUseCase;
    private final InitiativeOwnerContextQueryUseCase initiativeOwnerContextQueryUseCase;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final UserBusinessContextQueryUseCase userBusinessContextQueryUseCase;
    private final UserBusinessCandidateQueryPort userBusinessCandidateQueryPort;

    @Override
    public List<UserBusinessContextDto> getCandidates(Long initiativeId, Long userId) {
        InitiativeContextDto context = initiativeContextQueryUseCase.getContext(initiativeId);
        InitiativeOwnerContextDto ownerContext = initiativeOwnerContextQueryUseCase.getOwnerContext(initiativeId);
        Long businessId = context.getBusinessId();
        List<Long> excludedUserIds = new ArrayList<>();
        if (ownerContext.getPmoId() != null) {
            excludedUserIds.add(ownerContext.getPmoId());
        }
        if (ownerContext.getModuleControllerId() != null) {
            excludedUserIds.add(ownerContext.getModuleControllerId());
        }
        if (ownerContext.getBoardCoachId() != null) {
            excludedUserIds.add(ownerContext.getBoardCoachId());
        }
        if (ownerContext.getModuleLeaderId() != null) {
            excludedUserIds.add(ownerContext.getModuleLeaderId());
        }

        Optional<String> roleCodeOpt = userBusinessRoleQueryUseCase.findRoleCode(userId, businessId);
        String roleCode = roleCodeOpt.orElseThrow(() -> new CustomApiException(
                BaseErrorCode.INVALID_REQUEST,
                "roleCode not found. userId=" + userId + ", businessId=" + businessId));

        if (ROLE_BOARD_COACH.equals(roleCode)) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "Board Coach cannot be a measure owner.");
        }

        if (ROLE_MEASURE_OWNER.equals(roleCode)) {
            if (excludedUserIds.contains(userId)) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "Measure Owner is already assigned as initiative owner.");
            }
            UserBusinessContextDto self = userBusinessContextQueryUseCase.getContext(userId, businessId);
            return List.of(self);
        }

        return userBusinessCandidateQueryPort.findCandidates(businessId, excludedUserIds);
    }
}
