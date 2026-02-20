package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeContextQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryRequest;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL0UseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureTemporarySaveIL0Service implements NodeMeasureTemporarySaveIL0UseCase {

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final InitiativeContextQueryUseCase initiativeContextQueryUseCase;
    private final NodeContextQueryPort nodeContextQueryPort;

    @Override
    public Long saveTemporary(SaveNodeMeasureTemporaryRequest request) {
        String updId = ContextInfoUtil.getContextMemberNoToString();

        // 기존 measure 조회 (없으면 INVALID_REQUEST)
        NodeMeasure measure = nodeMeasureQueryPort.findById(request.getMeasureId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
        Long businessId = measure.getNodeBusinessId();

        // initiativeId: null이면 기존 measure의 nodeInitiativeId 그대로 사용, 있으면 해당 initiative가 동일 business 소속인지 검증
        Long initiativeId = request.getInitiativeId();
        if (initiativeId == null) {
            initiativeId = measure.getNodeInitiativeId();
        } else {
            Optional<InitiativeContextDto> contextOpt = initiativeContextQueryPort.findContextByInitiativeId(initiativeId);
            InitiativeContextDto context = contextOpt.orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
            if (!Objects.equals(context.getBusinessId(), businessId)) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
        }

        // 이름이 바뀌는 경우에만 기존 메서드로 동일 initiative 하위 name 중복 검사
        if (!Objects.equals(request.getName(), measure.getName())
                && nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(initiativeId, request.getName())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
        }

        // command 생성 후 staffing 설정: initiative 변경 시 해당 initiative staffing + 요청 measureOwnerId(있으면), 미변경 시 기존 measure staffing 유지
        NodeMeasureTemporarySaveCommand command = NodeMeasureTemporarySaveCommand.of(request, initiativeId);
        if (Objects.equals(initiativeId, measure.getNodeInitiativeId())) {
            command.setPmoId(measure.getPmoId());
            command.setModuleLeaderId(measure.getModuleLeaderId());
            command.setModuleControllerId(measure.getModuleControllerId());
            command.setBoardCoachId(measure.getBoardCoachId());
            if (command.getMeasureOwnerId() == null) {
                command.setMeasureOwnerId(measure.getMeasureOwnerId());
            }
        } else {
            NodeContextDto initiativeContext = nodeContextQueryPort.findInitiativeContext(initiativeId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
            command.setPmoId(initiativeContext.getPmoId());
            command.setModuleLeaderId(initiativeContext.getModuleLeaderId());
            command.setModuleControllerId(initiativeContext.getModuleControllerId());
            command.setBoardCoachId(initiativeContext.getBoardCoachId());
            if (command.getMeasureOwnerId() == null) {
                command.setMeasureOwnerId(measure.getMeasureOwnerId());
            }
        }

        nodeMeasureCommandPort.updateTemporaryForIL0(request.getMeasureId(), command, updId);

        // initiative 변경 시에만 node_measure_history 기입. 기입 시 from_node_module_id, to_node_module_id 반드시 설정 (변경 없으면 같은 번호, is_changed_* = false)
        if (!Objects.equals(initiativeId, measure.getNodeInitiativeId())) {
            InitiativeContextDto oldInitiativeContext = initiativeContextQueryUseCase.getContext(measure.getNodeInitiativeId());
            InitiativeContextDto newInitiativeContext = initiativeContextQueryUseCase.getContext(initiativeId);
            Long fromNodeModuleId = oldInitiativeContext.getModuleId();
            Long toNodeModuleId = newInitiativeContext.getModuleId();

            NodeMeasure updatedMeasure = nodeMeasureQueryPort.findById(request.getMeasureId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
            NodeMeasureHistoryChangeCommand historyCommand = NodeMeasureHistoryChangeCommandMapper.from(updatedMeasure);
            historyCommand.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.MOVE_NODE.getCode());
            historyCommand.setFromNodeModuleId(fromNodeModuleId);
            historyCommand.setToNodeModuleId(toNodeModuleId);
            historyCommand.setIsChangedNodeModuleId(!Objects.equals(fromNodeModuleId, toNodeModuleId));
            historyCommand.setIsChangedNodeInitiativeId(true);
            nodeMeasureHistoryCommandPort.saveChangeRecord(historyCommand, updId);
        }

        return request.getMeasureId();
    }
}
