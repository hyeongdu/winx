package com.lge.winx.account.access.application;

import com.lge.winx.account.access.application.dto.UserBusinessContextDto;
import com.lge.winx.account.access.application.port.MeasureOwnerCandidateQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessContextQueryUseCase;
import com.lge.winx.account.access.application.port.UserBusinessRoleQueryUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessCandidateQueryPort;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.repository.NodeInitiativeRepository;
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
    private final NodeInitiativeRepository nodeInitiativeRepository;
    private final UserBusinessRoleQueryUseCase userBusinessRoleQueryUseCase;
    private final UserBusinessContextQueryUseCase userBusinessContextQueryUseCase;
    private final UserBusinessCandidateQueryPort userBusinessCandidateQueryPort;

    @Override
    public List<UserBusinessContextDto> getCandidates(Long initiativeId, Long userId) {
        InitiativeContextDto context = initiativeContextQueryUseCase.getContext(initiativeId);
        Long businessId = context.getBusinessId();

        NodeInitiative initiative = nodeInitiativeRepository.findById(initiativeId)
                .orElseThrow(() -> new CustomApiException(
                        BaseErrorCode.NODE_INITIATIVE_NOT_FOUND,
                        "Initiative not found: " + initiativeId));

        List<Long> excludedUserIds = new ArrayList<>();
        if (initiative.getPmoId() != null) {
            excludedUserIds.add(initiative.getPmoId());
        }
        if (initiative.getModuleControllerId() != null) {
            excludedUserIds.add(initiative.getModuleControllerId());
        }
        if (initiative.getBoardCoachId() != null) {
            excludedUserIds.add(initiative.getBoardCoachId());
        }
        if (initiative.getModuleLeaderId() != null) {
            excludedUserIds.add(initiative.getModuleLeaderId());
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
