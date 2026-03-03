package com.lge.winx.biz.measure.submission.application;

import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialSavePort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionSavePort;
import com.lge.winx.biz.measure.submission.api.dto.request.SubmitMeasureRequest;
import com.lge.winx.biz.measure.submission.application.port.MeasureSubmissionUseCase;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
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

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasureLogQueryPort measureLogQueryPort;
    private final MeasureSubmissionQueryPort measureSubmissionQueryPort;
    private final MeasureSubmissionPotentialQueryPort measureSubmissionPotentialQueryPort;
    private final MeasureSubmissionSavePort measureSubmissionSavePort;
    private final MeasureSubmissionPotentialSavePort measureSubmissionPotentialSavePort;

    @Override
    public void submit(Long measureId, SubmitMeasureRequest request) {
        // 1. AC0000 제외한 active Potential 조회
        List<MeasurePotential> potentials = measurePotentialQueryPort
                .findActiveByNodeMeasureId(measureId)
                .stream()
                .filter(p -> !EXCLUDED_ACCOUNT_CODE.equals(p.getMeasureAccountCode()))
                .toList();

        // Potential이 없으면 제출 불가
        if (potentials.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.POTENTIAL_NOT_EXISTS);
        }

        // TODO: Freezing 여부 체크 필요 (freezing 상태이면 제출 불가)
        // TODO: 제출 마감일 체크 필요 (마감일 이후이면 제출 불가)

        // 2. stale 검증
        validateNotStale(measureId, request.getFetchedAt());

        LocalDateTime now = AppClock.nowDateTime();
        int currentYear = now.getYear();
        int currentMonth = now.getMonthValue();

        // 3. 중복 제출 검증 및 Submission 저장/업데이트
        MeasureSubmission savedSubmission = resolveSubmission(
                measureId, currentYear, currentMonth, request, now);

        // 4. Potential ID 목록으로 Detail 한 번에 bulk 조회 (Potential:Detail = 1:1)
        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        List<MeasurePotentialDetail> allDetails = measurePotentialDetailQueryPort
                .findByMeasurePotentialIdIn(potentialIds);

        // potentialId → single detail 매핑 (1:1)
        Map<Long, MeasurePotentialDetail> detailByPotentialId = allDetails.stream()
                .collect(Collectors.toMap(MeasurePotentialDetail::getMeasurePotentialId, d -> d,
                        (a, b) -> {
                            log.warn("[MeasureSubmission] potentialId={} 중복 detail 발견. 첫 번째 데이터 사용.",
                                    a.getMeasurePotentialId());
                            return a;
                        }));

        // 5. 각 Potential → MeasureSubmissionPotential + SubmissionPotentialDetail 저장
        // (1:1)
        for (MeasurePotential potential : potentials) {
            MeasureSubmissionPotential sp = new MeasureSubmissionPotential();
            sp.setMeasureSubmissionId(savedSubmission.getId());
            sp.setMeasurePotentialId(potential.getId());
            sp.setAccountCode(potential.getMeasureAccountCode());
            sp.setAccountName(potential.getMeasureAccountName());
            sp.setTrackingId(potential.getTrackingId());
            sp.setRegDtm(now);
            MeasureSubmissionPotential savedSp = measureSubmissionPotentialSavePort.save(sp);

            MeasurePotentialDetail d = detailByPotentialId.get(potential.getId());
            if (d == null) {
                log.warn("[MeasureSubmission] measureId={}, potentialId={} detail이 없어 제출 항목에서 제외.",
                        measureId, potential.getId());
                continue;
            }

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
            measureSubmissionPotentialSavePort.saveAllDetails(List.of(sd));
        }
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
            Long measureId, int year, int month, SubmitMeasureRequest request, LocalDateTime now) {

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
            submission.setComment(request.getComment());
            submission.setSubmittedDate(now);
            submission.setRegDtm(now);
            return measureSubmissionSavePort.save(submission);
        }

        // 재제출: ID 일치 확인
        if (existing == null || !requestedId.equals(existing.getId())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST); // TODO: 재제출 불일치 전용 에러코드 추가 시 교체
        }

        // 기존 Potential/Detail 삭제 (Detail 먼저 삭제)
        List<Long> existingPotentialIds = measureSubmissionPotentialQueryPort
                .findByMeasureSubmissionId(existing.getId())
                .stream().map(MeasureSubmissionPotential::getId).toList();
        measureSubmissionPotentialSavePort.deleteDetailsByMeasureSubmissionPotentialIdIn(existingPotentialIds);
        measureSubmissionPotentialSavePort.deleteByMeasureSubmissionId(existing.getId());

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
