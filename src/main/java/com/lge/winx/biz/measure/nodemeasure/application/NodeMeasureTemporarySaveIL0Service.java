package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL0UseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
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
    private final InitiativeContextQueryPort initiativeContextQueryPort;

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

        NodeMeasureTemporarySaveCommand command = NodeMeasureTemporarySaveCommand.of(request, initiativeId);
        nodeMeasureCommandPort.updateTemporaryForIL0(request.getMeasureId(), command, updId);
        return request.getMeasureId();
    }
}
