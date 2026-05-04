package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 보안 설정/해제 커맨드 서비스 간 공통 검증·유틸 (UseCase는 분리 유지).
 */
final class MeasureSecurityCommandHelper {

    private static final Logger log = LoggerFactory.getLogger(MeasureSecurityCommandHelper.class);

    private MeasureSecurityCommandHelper() {
    }

    /** ID 목록에서 null을 빼고 중복을 제거한다. 처음 나온 순서를 유지한다. */
    static List<Long> distinctIds(List<Long> raw) {
        if (raw == null) {
            return List.of();
        }
        return raw.stream().filter(Objects::nonNull).collect(Collectors.toCollection(LinkedHashSet::new)).stream().toList();
    }

    /**
     * 각 Measure가 존재하고, 모두 {@code businessId} 소속인지 검사한다.
     * 없으면 {@link BaseErrorCode#MEASURE_NOT_FOUND}, 소속이 다르면 {@link BaseErrorCode#INVALID_REQUEST} (원인은 로그).
     */
    static void validateMeasuresInBusiness(NodeMeasureQueryPort nodeMeasureQueryPort, Long businessId, List<Long> measureIds) {
        for (Long measureId : measureIds) {
            NodeMeasure measure = nodeMeasureQueryPort.findById(measureId)
                    .orElseThrow(() -> {
                        log.warn("MeasureSecurity validation: measure not found | measureId={}", measureId);
                        return new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND);
                    });
            if (!businessId.equals(measure.getNodeBusinessId())) {
                log.warn(
                        "MeasureSecurity validation: business mismatch | measureId={} expectedBusinessId={} actual={}",
                        measureId,
                        businessId,
                        measure.getNodeBusinessId());
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
        }
    }

    /**
     * reader ID마다 해당 사업 맥락에서 사용자 프로필이 조회되는지 검사한다. 목록이 비어 있으면 아무 것도 하지 않는다.
     * 조회되지 않는 ID가 있으면 {@link BaseErrorCode#INVALID_REQUEST} (원인은 로그).
     */
    static void validateReadersInBusiness(
            NodeStaffingUserQueryPort nodeStaffingUserQueryPort, Long businessId, List<Long> readerIds) {
        if (readerIds.isEmpty()) {
            return;
        }
        List<UserStaffingDto> found = nodeStaffingUserQueryPort.findUsersByBusinessIdAndUserIds(businessId, readerIds, "ko");
        Set<Long> foundIds = found.stream().map(UserStaffingDto::getUserId).collect(Collectors.toSet());
        for (Long readerId : readerIds) {
            if (!foundIds.contains(readerId)) {
                log.warn("MeasureSecurity setup validation: reader not in business | readerId={} businessId={}", readerId, businessId);
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
        }
    }
}
