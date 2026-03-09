package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureListCompleteRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureListCompleteSingleUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureListCompleteUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure List 종료(Complete) UseCase 구현.
 * 전체 검증(존재, 해당 nodeBusinessId 소속, 이미 Drop/종료 아님) 후 건별 종료 처리. 추후 루프 내 권한 체크 적용 가능.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureListCompleteService implements MeasureListCompleteUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureListCompleteSingleUseCase measureListCompleteSingleUseCase;

    @Override
    public void complete(MeasureListCompleteRequest request) {
        Long nodeBusinessId = request.getNodeBusinessId();
        List<Long> measureIds = request.getMeasureIds();
        int requestCount = measureIds != null ? measureIds.size() : 0;
        log.info("[MeasureListComplete] start nodeBusinessId={}, measureIdsCount={}, measureIds={}", nodeBusinessId, requestCount, measureIds);

        if (measureIds == null || measureIds.isEmpty()) {
            log.warn("[MeasureListComplete] validation failed: measureIds empty");
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "measureIds는 비어 있을 수 없습니다.");
        }

        // 1단계: 전체 검증 (존재, 해당 nodeBusinessId 소속, 이미 Drop/종료 아님)
        List<NodeMeasure> measures = nodeMeasureQueryPort.findAllById(measureIds);
        validateAll(measureIds, measures, nodeBusinessId);
        log.info("[MeasureListComplete] validation passed nodeBusinessId={}, validCount={}", nodeBusinessId, measures.size());

        // 2단계: 건별 처리 (추후 권한 체크는 여기에서)
        for (NodeMeasure measure : measures) {
            measureListCompleteSingleUseCase.process(measure);
        }
        log.info("[MeasureListComplete] completed nodeBusinessId={}, processedCount={}", nodeBusinessId, measures.size());
    }

    private void validateAll(List<Long> requestedIds, List<NodeMeasure> foundMeasures, Long nodeBusinessId) {
        Set<Long> foundIds = foundMeasures.stream().map(NodeMeasure::getId).collect(Collectors.toSet());
        List<Long> missingIds = requestedIds.stream().filter(id -> !foundIds.contains(id)).toList();
        if (!missingIds.isEmpty()) {
            log.warn("[MeasureListComplete] validation failed: measure not found measureIds={}", missingIds);
            throw new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND);
        }

        List<NodeMeasure> notUnderBusiness = foundMeasures.stream()
                .filter(m -> !nodeBusinessId.equals(m.getNodeBusinessId()))
                .toList();
        if (!notUnderBusiness.isEmpty()) {
            List<Long> ids = notUnderBusiness.stream().map(NodeMeasure::getId).toList();
            log.warn("[MeasureListComplete] validation failed: measure not under business nodeBusinessId={}, measureIds={}", nodeBusinessId, ids);
            throw new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND);
        }

        List<NodeMeasure> invalidStatus = foundMeasures.stream()
                .filter(m -> ComMeasureStatusCode.DROP.getCode().equals(m.getMeasureStatusCode())
                        || ComMeasureStatusCode.COMPLETED.getCode().equals(m.getMeasureStatusCode()))
                .toList();
        if (!invalidStatus.isEmpty()) {
            List<Long> ids = invalidStatus.stream().map(NodeMeasure::getId).toList();
            log.warn("[MeasureListComplete] validation failed: already drop or completed measureIds={}", ids);
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }
    }
}
