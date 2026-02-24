package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureSimpleItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureOptionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSimpleListUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeMeasureSimpleListService implements NodeMeasureSimpleListUseCase {

        private final NodeMeasureQueryPort nodeMeasureQueryPort;

        @Override
        public List<NodeMeasureSimpleItemResponse> getMeasureByKeyword(Long businessId, Integer year, Boolean isActive,
                        String keyword) {
                if (businessId == null) {
                        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
                }
                String keywordParam = (keyword != null && !keyword.isBlank()) ? keyword.trim() : null;
                List<NodeMeasure> list = nodeMeasureQueryPort.findByNodeBusinessIdAndYearAndIsActive(businessId, year,
                                isActive,
                                keywordParam);
                return list.stream()
                                .map(n -> NodeMeasureSimpleItemResponse.builder()
                                                .id(n.getId())
                                                .trackingId(n.getTrackingId())
                                                .name(n.getName())
                                                .build())
                                .toList();
        }

        @Override
        public List<NodeMeasureOptionResponse> getMeasureOptions() {
                List<NodeMeasure> list = nodeMeasureQueryPort.findOptions();
                return list.stream()
                                .map(n -> NodeMeasureOptionResponse.builder()
                                                .no(n.getId())
                                                .trackingId(n.getTrackingId())
                                                .name(n.getName())
                                                .build())
                                .toList();
        }
}
