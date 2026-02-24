package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureIl2SaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComMeasureLogTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureIl2SaveService implements NodeMeasureIl2SaveUseCase {

        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final NodeMeasureCommandPort nodeMeasureCommandPort;
        private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
        private final NodeMeasureHistoryQueryPort nodeMeasureHistoryQueryPort;
        private final MeasureLogCommandPort measureLogCommandPort;

        @Override
        public void save(SaveNodeMeasureIl2Request request) {
                String requestId = ContextInfoUtil.getContextMemberNoToString();

                if (request == null || request.getBusinessId() == null || request.getMeasureId() == null) {
                        log.warn("saveExecution invalid request: requesterId={}, request={}", requestId, request);
                        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
                }

                NodeMeasure measure = nodeMeasureQueryPort.findById(request.getMeasureId())
                                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND,
                                                "id: " + request.getMeasureId()));

                if (!Objects.equals(measure.getNodeBusinessId(), request.getBusinessId())) {
                        log.warn("saveExecution business mismatch: requesterId={}, requestBusinessId={}, measureBusinessId={}, measureId={}",
                                        requestId, request.getBusinessId(), measure.getNodeBusinessId(),
                                        request.getMeasureId());
                        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
                }

                if (!MeasureLevelCode.IL2.getCode().equals(measure.getMeasureLevelCode())) {
                        log.warn("saveExecution invalid level: requesterId={}, measureId={}, expectedLevel={}, actualLevel={}",
                                        requestId, request.getMeasureId(), MeasureLevelCode.IL2.getCode(),
                                        measure.getMeasureLevelCode());
                        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
                }

                log.info("saveExecution request: requesterId={}, businessId={}, measureId={}",
                                requestId, request.getBusinessId(), request.getMeasureId());

                nodeMeasureCommandPort.updateForIL2(
                                request.getBusinessId(),
                                request.getMeasureId(),
                                request.getMeasureCustomizedCode(),
                                request.getMeasureFrequencyCode(),
                                request.getDescription(),
                                request.getAssumptionOfMeasure(),
                                requestId);

                NodeMeasureHistoryChangeCommand command = NodeMeasureHistoryChangeCommandMapper.fromIl2Save(measure,
                                request);
                int version = nodeMeasureHistoryQueryPort.findMaxVersionByNodeMeasureId(measure.getId())
                                .map(v -> v + 1)
                                .orElse(1);
                command.setVersion(version);

                Long historyId = nodeMeasureHistoryCommandPort.saveChangeRecord(
                                command,
                                requestId);

                measureLogCommandPort.save(
                                request.getMeasureId(),
                                measure.getMeasureLevelCode(),
                                ComMeasureLogTargetCode.MEASURE.getCode(),
                                ComMeasureLogTypeCode.MEASURE_UPDATE_INFO.getCode(),
                                historyId);
        }
}
