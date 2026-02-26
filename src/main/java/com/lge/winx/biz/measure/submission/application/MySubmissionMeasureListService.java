package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.MySubmissionMeasureItemResponse;
import com.lge.winx.biz.measure.submission.application.port.MySubmissionMeasureListUseCase;
import com.lge.winx.biz.measure.submission.persistence.port.MySubmissionMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MySubmissionMeasureListService implements MySubmissionMeasureListUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MySubmissionMeasureQueryPort submissionQueryPort;

    @Override
    public List<MySubmissionMeasureItemResponse> getMySubmissionMeasures() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();

        // 1. 담당자인 전체 Measure 목록 조회
        List<NodeMeasure> myMeasures = nodeMeasureQueryPort.findByMeasureOwnerId(userId);

        if (myMeasures.isEmpty()) {
            return List.of();
        }

        // 2. Measure ID 목록 추출 및 제출 이력(Submissions) 보유 여부 필터링
        List<Long> measureIds = myMeasures.stream()
                .map(NodeMeasure::getId)
                .toList();

        Set<Long> submittedMeasureIds = submissionQueryPort.findSubmittedMeasureIds(measureIds);

        // 3. 응답 DTO 조합 (상태명 맵핑 및 제출 여부 결합)
        return myMeasures.stream()
                .map(measure -> mapToResponse(measure, submittedMeasureIds.contains(measure.getId())))
                .toList();
    }

    private MySubmissionMeasureItemResponse mapToResponse(NodeMeasure measure, boolean isSubmitted) {

        return MySubmissionMeasureItemResponse.builder()
                .measureId(measure.getId())
                .trackingId(measure.getTrackingId())
                .measureName(measure.getName())
                .measureStatus(
                        ComMeasureStatusCode.fromCode(measure.getMeasureStatusCode()).getName()
                )
                .isSubmitted(isSubmitted)
                .build();
    }
}
