package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.freezing.application.port.FreezingActiveCheckUseCase;
import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.freezing.persistence.port.DeadlineSettingQueryPort;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureHistoryLogSaveUseCase;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.submission.domain.DeadlineDateResolver;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialSavePort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionSavePort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionTaskSavePort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.request.SubmitMeasureRequest;
import com.lge.winx.biz.measure.submission.application.port.MeasureSubmissionUseCase;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureSubmissionService implements MeasureSubmissionUseCase {

    private static final String EXCLUDED_ACCOUNT_CODE = "AC0000";

    private static final List<String> POTENTIAL_LOG_TARGET_CODES = List.of("01", "02");

    private final UserBusinessRoleResolver userBusinessRoleResolver;

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasureLogQueryPort measureLogQueryPort;
    private final MeasureSubmissionQueryPort measureSubmissionQueryPort;
    private final MeasureSubmissionPotentialQueryPort measureSubmissionPotentialQueryPort;
    private final MeasureSubmissionSavePort measureSubmissionSavePort;
    private final MeasureSubmissionPotentialSavePort measureSubmissionPotentialSavePort;
    private final MeasureSubmissionTaskSavePort measureSubmissionTaskSavePort;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureHistoryLogSaveUseCase measureHistoryLogSaveUseCase;
    private final FreezingActiveCheckUseCase freezingActiveCheckUseCase;
    private final DeadlineSettingQueryPort deadlineSettingQueryPort;

    @Override
    public void submit(Long measureId, SubmitMeasureRequest request) {
        String requesterId = ContextInfoUtil.getContextMemberNoToString();
        Long userId = ContextInfoUtil.getContextMemberNoToLong();

        // 1. NodeMeasure 조회
        NodeMeasure nodeMeasure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "NodeMeasure not found: " + measureId));

        // 2. 제출 권한 검증
        validateSubmitPermission(userId, nodeMeasure);

        MeasureLevelCode levelCode = MeasureLevelCode.fromCode(nodeMeasure.getMeasureLevelCode());
        if (levelCode.getCode().compareTo(MeasureLevelCode.IL2.getCode()) < 0) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }

        if (!ComMeasureStatusCode.START.getCode().equals(nodeMeasure.getMeasureStatusCode())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }

        // 2. AC0000 제외한 active Potential 조회
        List<MeasurePotential> potentials = measurePotentialQueryPort
                .findActiveByNodeMeasureId(measureId)
                .stream()
                .filter(p -> !EXCLUDED_ACCOUNT_CODE.equals(p.getMeasureAccountCode()))
                .toList();

        // Potential이 없으면 제출 불가
        if (potentials.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.POTENTIAL_NOT_EXISTS);
        }

        Long businessId = nodeMeasure.getNodeBusinessId();

        // Freezing 여부 체크 (freezing 기간이면 제출 불가)
        if (freezingActiveCheckUseCase.isFreezingActive(businessId)) {
            throw new CustomApiException(BaseErrorCode.SUBMISSION_FREEZING);
        }

        // 제출 마감일 체크 (마감일 이후이면 제출 불가)
        DeadlineSetting deadlineSetting = deadlineSettingQueryPort
                .findActiveByBusinessId(businessId)
                .orElse(null);

        LocalDateTime deadlineDateTime = DeadlineDateResolver.resolve(deadlineSetting);
        if (AppClock.nowDateTime().isAfter(deadlineDateTime)) {
            throw new CustomApiException(BaseErrorCode.SUBMISSION_DEADLINE_EXCEEDED);
        }

        // 2. stale 검증
        validateNotStale(measureId, request.getFetchedAt());

        LocalDateTime now = AppClock.nowDateTime();
        int currentYear = now.getYear();
        int currentMonth = now.getMonthValue();

        // 3. 중복 제출 검증 및 Submission 저장/업데이트
        MeasureSubmission savedSubmission = resolveSubmission(
                measureId, currentYear, currentMonth, request, now, nodeMeasure, requesterId);

        // 5. Potential ID 목록으로 Detail 한 번에 bulk 조회 (Potential:Detail = 1:N, 연도별 다건)
        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        List<MeasurePotentialDetail> allDetails = measurePotentialDetailQueryPort
                .findByMeasurePotentialIdIn(potentialIds);

        // potentialId → detail 목록 매핑 (1:N)
        Map<Long, List<MeasurePotentialDetail>> detailsByPotentialId = allDetails.stream()
                .collect(Collectors.groupingBy(MeasurePotentialDetail::getMeasurePotentialId));

        // 6. 각 Potential → MeasureSubmissionPotential + SubmissionPotentialDetail 저장 (1:N)
        for (MeasurePotential potential : potentials) {
            MeasureSubmissionPotential sp = new MeasureSubmissionPotential();
            sp.setMeasureSubmissionId(savedSubmission.getId());
            sp.setMeasurePotentialId(potential.getId());
            sp.setAccountCode(potential.getMeasureAccountCode());
            sp.setAccountName(potential.getMeasureAccountName());
            sp.setTrackingId(potential.getTrackingId());
            sp.setRegDtm(now);
            sp.setRegId(requesterId);
            MeasureSubmissionPotential savedSp = measureSubmissionPotentialSavePort.save(sp);

            List<MeasurePotentialDetail> details = detailsByPotentialId.get(potential.getId());
            if (details == null || details.isEmpty()) {
                log.warn("[MeasureSubmission] measureId={}, potentialId={} detail이 없어 제출 항목에서 제외.",
                        measureId, potential.getId());
                continue;
            }

            List<MeasureSubmissionPotentialDetail> sdList = details.stream()
                    .map(d -> {
                        MeasureSubmissionPotentialDetail sd = new MeasureSubmissionPotentialDetail();
                        sd.setMeasureSubmissionPotentialId(savedSp.getId());
                        sd.setMeasurePotentialDetailId(d.getId());
                        sd.setYear(d.getYear());
                        sd.setAmountJan(nullSafe(d.getAmountJan()));
                        sd.setAmountFeb(nullSafe(d.getAmountFeb()));
                        sd.setAmountMar(nullSafe(d.getAmountMar()));
                        sd.setAmountApr(nullSafe(d.getAmountApr()));
                        sd.setAmountMay(nullSafe(d.getAmountMay()));
                        sd.setAmountJun(nullSafe(d.getAmountJun()));
                        sd.setAmountJul(nullSafe(d.getAmountJul()));
                        sd.setAmountAug(nullSafe(d.getAmountAug()));
                        sd.setAmountSep(nullSafe(d.getAmountSep()));
                        sd.setAmountOct(nullSafe(d.getAmountOct()));
                        sd.setAmountNov(nullSafe(d.getAmountNov()));
                        sd.setAmountDec(nullSafe(d.getAmountDec()));
                        sd.setTotalAmount(calcTotal(d));
                        sd.setRegDtm(now);
                        sd.setRegId(requesterId);
                        return sd;
                    })
                    .toList();
            measureSubmissionPotentialSavePort.saveAllDetails(sdList);
        }

        // 7. Task 스냅샷 저장
        List<MeasureTask> tasks = measureTaskQueryPort.findActiveByNodeMeasureId(measureId);
        List<MeasureSubmissionTask> submissionTasks = tasks.stream()
                .map(t -> {
                    MeasureSubmissionTask st = new MeasureSubmissionTask();
                    st.setMeasureSubmissionId(savedSubmission.getId());
                    st.setMeasureTaskId(t.getId());
                    st.setName(t.getAction());
                    st.setTaskStatusCode(t.getTaskStatusCode());
                    st.setStartDate(t.getStartDate());
                    st.setEndDate(t.getEndDate());
                    st.setDiffEndDay(t.getDiffEndDay());
                    st.setComment(t.getRemarks());
                    st.setTrackingId(t.getTrackingId());
                    st.setRegDtm(now);
                    st.setRegId(requesterId);
                    return st;
                })
                .toList();
        measureSubmissionTaskSavePort.saveAll(submissionTasks);

        // 8. Submission 로그 저장
        measureHistoryLogSaveUseCase.saveSubmissionLog(nodeMeasure, savedSubmission.getId(), requesterId);

    }

    /**
     * 제출 권한 검증.
     * PMO/ADMIN: 사업 내 모든 Measure 제출 가능.
     * MEASURE_OWNER: nodeMeasure의 measureOwnerId와 일치할 때만 제출 가능.
     * 그 외: 제출 불가.
     */
    private void validateSubmitPermission(Long userId, NodeMeasure nodeMeasure) {
        Role role = userBusinessRoleResolver.findRole(userId, nodeMeasure.getNodeBusinessId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ACCESS_DENIED));

        if (role == Role.PMO || role == Role.ADMIN) {
            return;
        }
        if (role == Role.MEASURE_OWNER && userId.equals(nodeMeasure.getMeasureOwnerId())) {
            return;
        }
        throw new CustomApiException(BaseErrorCode.ACCESS_DENIED);
    }

    /**
     * fetchedAt 이후에 measureLog targetCode(01=Potential, 02=PotentialDetail) 해당 로그가
     * 있으면
     * 데이터가 변경된 것으로 간주하여 409 Conflict를 던진다.
     */
    private void validateNotStale(Long measureId, LocalDateTime fetchedAt) {
        if (fetchedAt == null) {
            return;
        }
        boolean changed = measureLogQueryPort.existsByNodeMeasureIdAndTargetCodesAndRegDtmAfter(
                measureId, POTENTIAL_LOG_TARGET_CODES, fetchedAt);
        if (changed) {
            throw new CustomApiException(BaseErrorCode.SUBMISSION_TASK_POTENTIAL);
        }
    }

    private BigDecimal nullSafe(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }

    /**
     * 현재 연월의 Submission을 조회하여 신규/업데이트를 결정한다.
     *
     * <ul>
     * <li>submissionId == null + 기존 없음 : 신규 저장
     * <li>submissionId == null + 기존 있음 : 중복 에러
     * <li>submissionId != null + ID 일치 : Potential/Detail 삭제 후 업데이트
     * <li>submissionId != null + 불일치 : 에러
     * </ul>
     */
    private MeasureSubmission resolveSubmission(
            Long measureId, int year, int month, SubmitMeasureRequest request, LocalDateTime now, NodeMeasure nodeMeasure, String regId) {

        MeasureSubmission existing = measureSubmissionQueryPort
                .findByNodeMeasureIdAndYearAndMonth(measureId, year, month)
                .orElse(null);

        Long requestedId = request.getSubmissionId();

        if (requestedId == null) {
            // 신규 제출인데 이미 기록이 있으면 에러
            if (existing != null) {
                throw new CustomApiException(BaseErrorCode.SUBMISSION_EXSITS); // TODO: 중복 제출 전용 에러코드 추가 시 교체
            }
            MeasureSubmission submission = new MeasureSubmission();
            submission.setNodeMeasureId(measureId);
            submission.setYear(year);
            submission.setMonth(month);
            submission.setMeasureLevelCode(nodeMeasure.getMeasureLevelCode());
            submission.setComment(request.getComment());
            submission.setSubmittedDate(now);
            submission.setRegDtm(now);
            submission.setRegId(regId);
            return measureSubmissionSavePort.save(submission);
        }

        // 재제출: ID 일치 확인
        if (existing == null || !requestedId.equals(existing.getId())) {
            log.warn("데이터 불일치 - 요청 ID: {}, 기존 ID: {}", requestedId, existing != null ? existing.getId() : null);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST); // TODO: 재제출 불일치 전용 에러코드 추가 시 교체
        }

        // 기존 Potential/Detail 삭제 (Detail 먼저 삭제)
        List<Long> existingPotentialIds = measureSubmissionPotentialQueryPort
                .findByMeasureSubmissionId(existing.getId())
                .stream().map(MeasureSubmissionPotential::getId).toList();
        measureSubmissionPotentialSavePort.deleteDetailsByMeasureSubmissionPotentialIdIn(existingPotentialIds);
        measureSubmissionPotentialSavePort.deleteByMeasureSubmissionId(existing.getId());

        // 기존 Task 삭제
        measureSubmissionTaskSavePort.deleteByMeasureSubmissionId(existing.getId());

        // MeasureSubmission 업데이트 후 저장
        existing.setComment(request.getComment());
        existing.setSubmittedDate(now);
        existing.setUpdDtm(now);
        return measureSubmissionSavePort.save(existing);
    }

    private BigDecimal calcTotal(MeasurePotentialDetail d) {
        return nullSafe(d.getAmountJan()).add(nullSafe(d.getAmountFeb()))
                .add(nullSafe(d.getAmountMar())).add(nullSafe(d.getAmountApr()))
                .add(nullSafe(d.getAmountMay())).add(nullSafe(d.getAmountJun()))
                .add(nullSafe(d.getAmountJul())).add(nullSafe(d.getAmountAug()))
                .add(nullSafe(d.getAmountSep())).add(nullSafe(d.getAmountOct()))
                .add(nullSafe(d.getAmountNov())).add(nullSafe(d.getAmountDec()));
    }
}
