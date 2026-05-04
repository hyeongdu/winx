package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureSecuritySetupRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecuritySetupUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSecurityUser;
import com.lge.winx.biz.measure.shared.persistence.mapper.MeasureSecurityUserMapper;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSecurityUserRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Measure 보안 설정: 대상 Measure에 {@code is_secure=true}를 적용하고, 열람(reader) 목록을 요청 기준으로 맞춘다.
 * <p>
 * readerIds가 비어 있으면 열람 행만 제거한 채 보안 플래그만 켠다(열람자 0명 허용). 비어 있지 않으면 해당 Measure의
 * 기존 {@code measure_security_user}를 모두 지운 뒤 동일 reader 집합으로 다시 적재한다(치환).
 * <p>
 * <b>선행 조건:</b> 사업 소속·reader 유효성만 검사한다. 이미 보안({@code is_secure=true})인지는 검사하지 않는다.
 * 이 커맨드가 플래그 켜기와 열람 목록 갱신을 한 번에 수행하므로, 비보안 Measure에도 동일하게 적용(재설정)할 수 있다.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureSecuritySetupService implements MeasureSecuritySetupUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final MeasureSecurityUserRepository measureSecurityUserRepository;
    private final NodeStaffingUserQueryPort nodeStaffingUserQueryPort;

    /**
     * 다건 Measure에 동일 정책 적용. 선검증(사업 소속·reader 존재) 후 루프에서 갱신하며, 예외 시 전체 롤백된다.
     */
    @Override
    public void setup(MeasureSecuritySetupRequest request) {
        // 요청에서 businessId·measure/reader ID 목록을 정리(null·중복 제거). Measure ID 없으면 여기서 예외.
        SetupContext ctx = normalizeSetupInput(request);
        // 커밋 전: Measure가 해당 사업 소속인지, reader ID가 사업 맥락에서 유효한지 검사.
        validateSetupPreconditions(ctx);
        // 각 Measure에 is_secure 반영 후 열람 행 치환(또는 reader 없으면 삭제만).
        applySecuritySetupAcrossMeasures(ctx);
    }

    /** 요청에서 businessId·measureIds·readerIds를 뽑아 null/중복을 정리한다. Measure ID가 하나도 없으면 예외. */
    private SetupContext normalizeSetupInput(MeasureSecuritySetupRequest request) {
        Long businessId = request.getBusinessId();
        List<Long> measureIds = MeasureSecurityCommandHelper.distinctIds(request.getNodeMeasureIds());
        if (measureIds.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        List<Long> readerIds = request.getReaderIds() == null
                ? List.of()
                : MeasureSecurityCommandHelper.distinctIds(request.getReaderIds());
        return new SetupContext(businessId, measureIds, readerIds);
    }

    /**
     * 커밋 전: 모든 Measure가 해당 사업 소속인지, reader ID가 사업 맥락에서 유효한지 검사한다.
     * {@code is_secure} 현재값은 검사하지 않는다(설정·재설정 동일 커맨드).
     */
    private void validateSetupPreconditions(SetupContext ctx) {
        MeasureSecurityCommandHelper.validateMeasuresInBusiness(
                nodeMeasureQueryPort, ctx.businessId(), ctx.measureIds());
        MeasureSecurityCommandHelper.validateReadersInBusiness(
                nodeStaffingUserQueryPort, ctx.businessId(), ctx.readerIds());
    }

    /**
     * 각 Measure에 {@code is_secure=true}를 반영하고, 기존 열람 행을 지운 뒤 readerIds가 있으면 동일 집합으로
     * 다시 저장한다.
     */
    private void applySecuritySetupAcrossMeasures(SetupContext ctx) {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        LocalDateTime now = AppClock.nowDateTime();
        for (Long measureId : ctx.measureIds()) {
            applySecuritySetupToOneMeasure(ctx.businessId(), measureId, ctx.readerIds(), updId, now);
        }
    }

    private void applySecuritySetupToOneMeasure(
            Long businessId, Long measureId, List<Long> readerIds, String updId, LocalDateTime now) {
        // 이 Measure에 보안 플래그(is_secure) 켜기 + 수정자 반영
        nodeMeasureCommandPort.updateIsSecure(businessId, measureId, true, updId);
        // 기존 열람 권한 행 전부 제거(치환 전 단계; 없으면 no-op)
        measureSecurityUserRepository.deleteByNodeMeasureId(measureId);
        measureSecurityUserRepository.flush();
        // 열람자 없이 보안만 켠 경우 여기서 끝
        if (readerIds.isEmpty()) {
            return;
        }
        // 요청 reader마다 measure_security_user 신규 행 구성 후 일괄 저장
        List<MeasureSecurityUser> readers = MeasureSecurityUserMapper.toNewRows(measureId, readerIds, updId, now);
        measureSecurityUserRepository.saveAll(readers);
    }

    private record SetupContext(Long businessId, List<Long> measureIds, List<Long> readerIds) {}
}
