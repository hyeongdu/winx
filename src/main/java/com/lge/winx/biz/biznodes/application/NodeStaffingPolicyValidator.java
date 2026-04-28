package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingChangeDecision;
import com.lge.winx.biz.biznodes.application.dto.RequestedStaffing;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NodeStaffingPolicyValidator {

    private final CandidateQueryUseCase candidateQueryUseCase;

    public void validateRequired(RequestedStaffing requested) {
        if (requested.pmoId() == null
                || requested.moduleLeaderId() == null
                || requested.moduleControllerId() == null
                || requested.boardCoachId() == null) {
            throw new CustomApiException(BaseErrorCode.NODE_INVALID_STAFFING);
        }
    }

    public void validateDetachedRequired(Boolean isAuthInheritanceDetached) {
        if (isAuthInheritanceDetached == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    public void validateForCreate(RequestedStaffing requested, Long businessId) {
        // 생성 시에는 최종 staffing 값을 그대로 저장하므로 중복과 후보 적격성만 공통 정책으로 검증한다.
        validateNoDuplicates(
                requested.pmoId(),
                requested.moduleLeaderId(),
                requested.moduleControllerId(),
                requested.boardCoachId()
        );
        validateStaffingRoles(requested, businessId);
    }

    public NodeStaffingChangeDecision prepareForUpdate(
            Long oldPmo,
            Long oldLeader,
            Long oldController,
            Long oldCoach,
            Boolean currentDetached,
            RequestedStaffing requested,
            Long businessId
    ) {
        // 현재값과 요청값을 비교해 staffing/detached 변경 여부를 먼저 계산한다.
        NodeStaffingChangeDecision decision = evaluate(
                oldPmo,
                oldLeader,
                oldController,
                oldCoach,
                currentDetached,
                requested
        );
        if (decision.isNoOp()) {
            return decision;
        }
        // 실제 변경이 있는 경우에만 상속 정책과 staffing 후보 검증을 수행한다.
        validateForUpdate(currentDetached, decision, requested, businessId);
        return decision;
    }

    private NodeStaffingChangeDecision evaluate(
            Long oldPmo,
            Long oldLeader,
            Long oldController,
            Long oldCoach,
            Boolean currentDetached,
            RequestedStaffing requested
    ) {
        boolean pmoChanged = !Objects.equals(oldPmo, requested.pmoId());
        boolean moduleLeaderChanged = !Objects.equals(oldLeader, requested.moduleLeaderId());
        boolean moduleControllerChanged = !Objects.equals(oldController, requested.moduleControllerId());
        boolean boardCoachChanged = !Objects.equals(oldCoach, requested.boardCoachId());
        boolean detachedChanged = currentDetached != null
                && hasDetachedChanged(currentDetached, requested.isAuthInheritanceDetached());
        return new NodeStaffingChangeDecision(
                pmoChanged,
                moduleLeaderChanged,
                moduleControllerChanged,
                boardCoachChanged,
                detachedChanged
        );
    }

    private void validateForUpdate(
            Boolean currentDetached,
            NodeStaffingChangeDecision decision,
            RequestedStaffing requested,
            Long businessId
    ) {
        // detached 개념이 있는 노드는 최종 요청 상태 기준으로 상속 모드 직접 수정 금지 정책을 검증한다.
        validateNotInheritedWhenStaffingChanged(
                currentDetached,
                requested.isAuthInheritanceDetached(),
                decision.staffingChanged()
        );
        if (decision.staffingChanged()) {
            // staffing 값이 실제로 바뀐 경우에만 중복 및 후보 적격성 검증을 수행한다.
            validateNoDuplicates(
                    requested.pmoId(),
                    requested.moduleLeaderId(),
                    requested.moduleControllerId(),
                    requested.boardCoachId()
            );
            validateStaffingRoles(requested, businessId);
        }
    }

    private void validateNotInheritedWhenStaffingChanged(
            Boolean currentDetached,
            Boolean requestedDetached,
            boolean staffingChanged
    ) {
        if (currentDetached == null) {
            // module처럼 detached 개념이 없는 노드는 상속 검증 대상이 아니다.
            return;
        }
        if (!Boolean.TRUE.equals(requestedDetached) && staffingChanged) {
            throw new CustomApiException(BaseErrorCode.NODE_STAFFING_UPDATE_NOT_ALLOWED_WHEN_INHERITED);
        }
    }

    private boolean hasDetachedChanged(Boolean currentDetached, Boolean requestedDetached) {
        return !Objects.equals(currentDetached, requestedDetached);
    }

    private void validateStaffingRoles(RequestedStaffing requested, Long businessId) {
        validateEligible(requested.pmoId(), businessId, CandidateType.PMO);
        validateEligible(requested.moduleLeaderId(), businessId, CandidateType.MODULE_LEADER);
        validateEligible(requested.moduleControllerId(), businessId, CandidateType.MODULE_CONTROLLER);
        validateEligible(requested.boardCoachId(), businessId, CandidateType.BOARD_COACH);
        if (requested.measureOwnerId() != null) {
            validateEligible(requested.measureOwnerId(), businessId, CandidateType.MEASURE_OWNER);
        }
    }

    private void validateEligible(Long userId, Long businessId, CandidateType candidateType) {
        if (!candidateQueryUseCase.isEligibleForStaffing(userId, businessId, candidateType)) {
            throw new CustomApiException(BaseErrorCode.NODE_STAFFING_CANDIDATE_NOT_ELIGIBLE);
        }
    }

    private void validateNoDuplicates(Long pmoId, Long moduleLeaderId, Long moduleControllerId, Long boardCoachId) {
        Set<Long> unique = new HashSet<>();
        unique.add(pmoId);
        unique.add(moduleLeaderId);
        unique.add(moduleControllerId);
        unique.add(boardCoachId);
        if (unique.size() != 4) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_STAFFING);
        }
    }
}
