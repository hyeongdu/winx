package com.lge.winx.biz.biznodes.application.port;

import com.lge.winx.biz.biznodes.application.dto.NodeStaffingSubtreeContext;

/**
 * 노드 staffing 변경 후 서브트리(하위 트리) 동기화 정책. 구현체만 교체하면 동작을 바꿀 수 있다.
 */
public interface NodeStaffingSubtreeUseCase {

    /** 조상 노드에 새 staffing이 반영된 직후, 그 노드 아래 서브트리에 맞춘다. */
    void syncStaffingToSubtree(NodeStaffingSubtreeContext context);
}
