package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureIl2SaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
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
        private final MeasureHistoryLogSaveUseCase measureHistoryLogSaveUseCase;
        private final UserBusinessRoleResolver userBusinessRoleResolver;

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

                MeasureLevelCode levelCode = MeasureLevelCode.fromCode(measure.getMeasureLevelCode());
                if (levelCode.getCode().compareTo(MeasureLevelCode.IL2.getCode()) < 0) {
                        log.warn("saveExecution invalid level: requesterId={}, measureId={}, expectedMinLevel={}, actualLevel={}",
                                        requestId, request.getMeasureId(), MeasureLevelCode.IL2.getCode(),
                                        measure.getMeasureLevelCode());
                        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
                }

                Long userId = ContextInfoUtil.getContextMemberNoToLong();
                Role role = userBusinessRoleResolver.findRole(userId, measure.getNodeBusinessId())
                                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED));

                if (role == Role.BOARD_COACH) {
                        throw new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);
                }

                if (levelCode.getCode().compareTo(MeasureLevelCode.IL3.getCode()) >= 0) {
                        if (role != Role.ADMIN && role != Role.PMO) {
                                throw new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);
                        }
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

                measureHistoryLogSaveUseCase.saveMeasureHistory(measure, request, requestId);
        }
}
