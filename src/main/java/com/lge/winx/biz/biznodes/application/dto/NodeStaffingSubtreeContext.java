package com.lge.winx.biz.biznodes.application.dto;

import com.lge.winx.biz.biznodes.domain.NodeType;
import java.time.LocalDateTime;

/**
 * 상위 노드 staffing을 반영한 뒤, 그 노드를 뿌리로 하는 서브트리에 동일 staffing을 맞출 때 넘기는 컨텍스트.
 * updatePmo/updateLeader/updateController/updateCoach 플래그가 true인 필드만 하위 노드에 전파한다.
 * 다른 구현에서는 필요 시 {@link #withAnchorNode(NodeType, Long)}로 기준 노드만 바꿔 재사용할 수 있다.
 */
public record NodeStaffingSubtreeContext(
        NodeType anchorNodeType,
        Long anchorNodeId,
        Long businessId,
        boolean updatePmo,
        boolean updateLeader,
        boolean updateController,
        boolean updateCoach,
        Long pmoId,
        Long moduleLeaderId,
        Long moduleControllerId,
        Long boardCoachId,
        String updId,
        LocalDateTime updDtm) {

    public boolean hasAnyUpdate() {
        return updatePmo || updateLeader || updateController || updateCoach;
    }

    public NodeStaffingSubtreeContext withAnchorNode(NodeType type, Long id) {
        return new NodeStaffingSubtreeContext(
                type,
                id,
                businessId,
                updatePmo,
                updateLeader,
                updateController,
                updateCoach,
                pmoId,
                moduleLeaderId,
                moduleControllerId,
                boardCoachId,
                updId,
                updDtm);
    }
}
