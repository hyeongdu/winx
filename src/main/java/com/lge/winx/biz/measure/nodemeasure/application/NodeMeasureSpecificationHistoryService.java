package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.query.NodeMeasureSpecificationHistoryQueryRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NodeMeasureSpecificationHistoryService implements NodeMeasureSpecificationHistoryUseCase {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMeasureSpecificationHistoryQueryRepository nodeMeasureSpecificationHistoryQueryRepository;

    @Override
    public Page<SpecificationHistoryItemResponse> getHistory(Long id, String lang, Pageable pageable) {
        if (id == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        var measure = nodeMeasureRepository.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));


        Page<SpecificationHistoryItemResponse> map = nodeMeasureSpecificationHistoryQueryRepository.findSpecificationHistory(
                        id, pageable)
                .map(item -> {
                    item.setMeasureTypeCode(measure.getMeasureTypeCode());
                    item.setPeriodStart(measure.getStartYear());
                    item.setPeriodEnd(measure.getEndYear());
                    return item;
                });

        log.info("test: {}", map.getContent().toString());

        return map;
    }
}
