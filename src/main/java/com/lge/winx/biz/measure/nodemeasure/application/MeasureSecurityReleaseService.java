package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecurityReleaseRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityReleaseUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSecurityUserRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 보안 해제: 대상 Measure가 <b>현재 보안({@code is_secure=true})인 경우에만</b> {@code is_secure=false}로 내리고,
 * 연결된 {@code measure_security_user} 행을 모두 삭제한다.
 * <p>
 * 설정({@link MeasureSecuritySetupService})과 달리, 해제는 “이미 보안인 Measure”에만 허용된다. 비보안 Measure가
 * ID 목록에 포함되면 {@link com.lge.winx.shared.code.BaseErrorCode#INVALID_REQUEST}(원인은 로그).
 * <p>
 * UI에서 비보안을 선택하지 않도록 가정하더라도, 서버에서 위 조건을 반드시 검증한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureSecurityReleaseService implements MeasureSecurityReleaseUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final MeasureSecurityUserRepository measureSecurityUserRepository;

    /**
     * 다건 Measure에 대해 선검증(존재·사업 소속·보안 여부) 후, 열람 행 삭제 및 플래그 해제를 수행한다. 예외 시 전체 롤백.
     */
    @Override
    public void release(MeasureSecurityReleaseRequest request) {
        // 요청에서 businessId·measure ID 목록을 정리(null·중복 제거). Measure ID 없으면 여기서 예외.
        ReleaseContext ctx = normalizeReleaseInput(request);
        // 커밋 전: 각 Measure가 존재·해당 사업 소속·is_secure=true(보안 Measure)인지 검사(한 건이라도 아니면 예외).
        validateReleasePreconditions(ctx);
        // 각 Measure에서 열람 행 제거 후 is_secure=false 반영.
        applySecurityReleaseAcrossMeasures(ctx);
    }

    /** 요청에서 businessId·measureIds를 뽑아 null/중복을 정리한다. Measure ID가 하나도 없으면 예외. */
    private ReleaseContext normalizeReleaseInput(MeasureSecurityReleaseRequest request) {
        Long businessId = request.getBusinessId();
        List<Long> measureIds = MeasureSecurityCommandHelper.distinctIds(request.getNodeMeasureIds());
        if (measureIds.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        return new ReleaseContext(businessId, measureIds);
    }

    /** 모든 대상 Measure가 존재·사업 소속·{@code is_secure=true}(보안 상태)인지 검사한다. */
    private void validateReleasePreconditions(ReleaseContext ctx) {
        for (Long measureId : ctx.measureIds()) {
            validateOneMeasureReleasable(ctx.businessId(), measureId);
        }
    }

    /**
     * Measure가 존재하고 {@code businessId} 소속이며 {@code is_secure=true}인지 검사한다. 아니면
     * {@link BaseErrorCode#MEASURE_NOT_FOUND} 또는 {@link BaseErrorCode#INVALID_REQUEST}(원인은 로그).
     */
    private void validateOneMeasureReleasable(Long businessId, Long measureId) {
        NodeMeasure m = nodeMeasureQueryPort
                .findById(measureId)
                .orElseThrow(() -> {
                    log.warn("MeasureSecurity release validation: measure not found | measureId={}", measureId);
                    return new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND);
                });
        if (!businessId.equals(m.getNodeBusinessId())) {
            log.warn(
                    "MeasureSecurity release validation: business mismatch | measureId={} expectedBusinessId={} actual={}",
                    measureId,
                    businessId,
                    m.getNodeBusinessId());
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        if (!Boolean.TRUE.equals(m.getIsSecure())) {
            log.warn("MeasureSecurity release validation: not secured | measureId={} businessId={}", measureId, businessId);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    /** 검증 통과 후 각 Measure에 열람 행 삭제 및 보안 플래그 해제를 적용한다. */
    private void applySecurityReleaseAcrossMeasures(ReleaseContext ctx) {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        for (Long measureId : ctx.measureIds()) {
            applySecurityReleaseToOneMeasure(ctx.businessId(), measureId, updId);
        }
    }

    private void applySecurityReleaseToOneMeasure(Long businessId, Long measureId, String updId) {
        // 연결된 열람 권한 행 전부 제거(없으면 no-op)
        measureSecurityUserRepository.deleteByNodeMeasureId(measureId);
        // 보안 플래그 해제 + 수정자 반영
        nodeMeasureCommandPort.updateIsSecure(businessId, measureId, false, updId);
    }

    private record ReleaseContext(Long businessId, List<Long> measureIds) {}
}
