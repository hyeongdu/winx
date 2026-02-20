package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * NodeMeasure 기준으로 NodeMeasureHistoryChangeCommand를 만들 때,
 * initiative context를 조회해 fromNodeModuleId, toNodeModuleId를 채워 넣는 Factory.
 * (from/to를 직접 알고 있으면 {@link NodeMeasureHistoryChangeCommandMapper#from(NodeMeasure, Long, Long)} 사용.)
 */
@Component
@RequiredArgsConstructor
public class NodeMeasureHistoryChangeCommandFactory {

    private final InitiativeContextQueryUseCase initiativeContextQueryUseCase;

    /**
     * measure의 initiative 소속 module로 fromNodeModuleId, toNodeModuleId를 채운 Command를 반환한다.
     */
    public NodeMeasureHistoryChangeCommand fromWithContext(NodeMeasure m) {
        Long moduleId = initiativeContextQueryUseCase.getContext(m.getNodeInitiativeId()).getModuleId();
        return NodeMeasureHistoryChangeCommandMapper.from(m, moduleId, moduleId);
    }
}
