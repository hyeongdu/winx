package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.component.MeasureIntermediateAccountValidator;
import com.lge.winx.biz.measure.nodemeasure.application.component.MeasurePotentialSnapshotUtil;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasurePotentialHistoryRecorder;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialUpdateSnapshotResult;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionSaveUseCase;
import com.lge.winx.biz.measure.potential.application.port.PotentialPlanCurrencyChangeUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.biz.measure.potential.application.common.PotentialMonthlyTotalUtil;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.util.EnumSet;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IL2 이상 노드 측정에 대해 Potential 실행(금액) 저장을 처리한다.
 * {@code id}가 null이면 신규 potential을 만들되, 동일 요청·DB에 이미 같은 계정(헤더)이 있으면 그 potential에 연도(detail) 행만 추가한다.
 * {@code id}가 있으면 해당 potential에 대해 {@code detailId} 또는 {@code year}로 detail을 찾아 갱신하고, 없으면 detail 행을 추가한다.
 * 요청에 없는 기존 활성 Potential은 soft-delete 한다.
 * 반영 전·후 스냅샷으로 {@link NodeMeasurePotentialHistoryRecorder}에 이력을 남긴다
 * (스냅샷 간 실질 변경이 없으면 이력을 남기지 않는다).
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class PotentialExecutionSaveService implements PotentialExecutionSaveUseCase {

        private static final Set<Role> IL3_ALLOWED_ROLES = EnumSet.of(
                Role.PMO, Role.ADMIN, Role.MODULE_CONTROLLER, Role.MODULE_LEADER, Role.MEASURE_OWNER);

        private final MeasurePotentialQueryPort measurePotentialQueryPort;
        private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
        private final MeasurePotentialDetailCommandPort measurePotentialDetailCommandPort;
        private final NodeMeasureQueryPort nodeMeasureQueryPort;
        private final NodeMeasurePotentialHistoryRecorder potentialHistoryRecorder;
        private final MeasureIntermediateAccountValidator measureIntermediateAccountValidator;
        private final UserBusinessRoleResolver userBusinessRoleResolver;
        private final PotentialPlanCurrencyChangeUseCase potentialPlanCurrencyChangeUseCase;

        /**
         * 통화 반영 → 계정 코드 검증 → 변경 전 스냅샷 → 항목별 insert/update → 미포함 분 soft-delete
         * → 변경 후 스냅샷 → 스냅샷에 차이가 있을 때만 Potential 히스토리 기록.
         */
        @Override
        public void savePotentials(SavePotentialExecutionRequest request) {
                Long nodeMeasureId = request.getNodeMeasureId();
                String userId = ContextInfoUtil.getContextMemberNoToString();

                int potentialSize = request.getPotentials() != null ? request.getPotentials().size() : 0;
                log.info("saveExecutionPotentials request: requesterId={}, nodeMeasureId={}, potentialSize={}", userId,
                                nodeMeasureId, potentialSize);

                LocalDateTime now = AppClock.nowDateTime();

                // 1. Measure 조회 + 레벨 검증 (IL2 이상)
                NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND,
                                                "id: " + nodeMeasureId));

                MeasureLevelCode levelCode = MeasureLevelCode.fromCode(measure.getMeasureLevelCode());
                if (levelCode.getCode().compareTo(MeasureLevelCode.IL2.getCode()) < 0) {
                        throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
                }

                // 2. 권한 검증 (IL3 이상은 PMO·ADMIN·ModuleController·ModuleLeader·MeasureOwner만 허용)
                if (levelCode.getCode().compareTo(MeasureLevelCode.IL3.getCode()) >= 0) {
                        Role role = userBusinessRoleResolver.findRole(Long.parseLong(userId), measure.getNodeBusinessId())
                                        .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED));
                        if (!IL3_ALLOWED_ROLES.contains(role)) {
                                throw new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);
                        }
                }

                // 3. Currency 변경 시 Plan Potential Detail에 환율 재적용
                String requestCurrency = request.getCurrency();
                if (requestCurrency != null && !requestCurrency.equals(measure.getCurrencyCode())) {
                        potentialPlanCurrencyChangeUseCase.applyPlanCurrencyChange(
                                nodeMeasureId,
                                measure.getNodeBusinessId(),
                                CurrencyCode.fromCode(measure.getCurrencyCode()),
                                CurrencyCode.fromCode(requestCurrency));
                }
                
                // 4. 계정 코드 검증 (중간 계정 코드 불가, 요청 내 중복 불가)
                measureIntermediateAccountValidator.validate(
                                measure.getNodeBusinessId(),
                                request.getPotentials().stream()
                                                .map(SavePotentialExecutionItemRequest::getMeasureAccountCode)
                                                .toList());
                measureIntermediateAccountValidator.assertNoDuplicatePotentialExecutionRowsPerYear(
                                request.getPotentials());

                // 5. 저장 전 활성 Potential·Detail 스냅샷 캡처 (Before)
                List<MeasurePotential> activeBefore = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
                Map<Long, MeasurePotential> oldPotentialById = MeasurePotentialSnapshotUtil.mapPotentialById(activeBefore);
                Map<Long, List<MeasurePotentialDetail>> oldDetailsByPotentialId =
                        snapshotDetailsCopied(activeBefore);

                log.info(
                                "[measure-capture] POTENTIAL BEFORE source=executionSave measureId={} requesterId={} dbActiveCount={} snapshotPotentialCount={} potentialIds={} detailRowCount={}",
                                nodeMeasureId,
                                userId,
                                activeBefore.size(),
                                oldPotentialById.size(),
                                sortedLongIds(oldPotentialById.keySet().stream()),
                                detailRowCount(oldDetailsByPotentialId));

                Map<Long, MeasurePotential> potentialMap = activeBefore.stream()
                                .collect(Collectors.toMap(MeasurePotential::getId, p -> p));

                Map<String, MeasurePotential> accountKeyToPotential = new HashMap<>();
                for (MeasurePotential p : activeBefore) {
                        accountKeyToPotential.put(accountDedupeKey(p), p);
                }

                // 6. 요청 항목 처리
                for (SavePotentialExecutionItemRequest item : request.getPotentials()) {
                        if (item.getId() == null) {
                                String key = accountDedupeKey(item);
                                MeasurePotential existing = accountKeyToPotential.get(key);
                                if (existing != null) {
                                        processPotentialExecution(existing, item, userId, now);
                                        item.setId(existing.getId());
                                        potentialMap.putIfAbsent(existing.getId(), existing);
                                } else {
                                        MeasurePotential created = createPotentialExecution(measure, item, userId, now);
                                        accountKeyToPotential.put(key, created);
                                        potentialMap.put(created.getId(), created);
                                }
                        } else {
                                MeasurePotential potential = getValidPotential(potentialMap, item.getId());
                                processPotentialExecution(potential, item, userId, now);
                        }
                }

                // 요청에 포함되지 않은 기존 활성 Potential은 soft-delete (isActive = false)
                // soft-delete된 potential은 after 스냅샷에 포함되지 않으므로 히스토리가 남지 않는다
                Set<Long> requestPotentialIds = request.getPotentials().stream()
                                .map(SavePotentialExecutionItemRequest::getId)
                                .filter(Objects::nonNull)
                                .collect(Collectors.toSet());

                potentialMap.values().stream()
                                .filter(p -> !requestPotentialIds.contains(p.getId()))
                                .forEach(p -> {
                                        p.setIsActive(false);
                                        p.setUpdId(userId);
                                        p.setUpdDtm(now);
                                        measurePotentialQueryPort.save(p);
                                });

                // 7. 저장 후 스냅샷 캡처 + 중복 계정 코드 최종 검증 (After)
                List<MeasurePotential> activeAfter = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
                validateNoDuplicateAccountCodes(activeAfter);
                Map<Long, MeasurePotential> newPotentialById = MeasurePotentialSnapshotUtil.mapPotentialById(activeAfter);
                Map<Long, List<MeasurePotentialDetail>> newDetailsByPotentialId =
                        snapshotDetailsCopied(activeAfter);

                PotentialUpdateSnapshotResult snapshots = PotentialUpdateSnapshotResult.builder()
                                .measureId(nodeMeasureId)
                                .oldPotentialById(oldPotentialById)
                                .newPotentialById(newPotentialById)
                                .oldDetailsByPotentialId(oldDetailsByPotentialId)
                                .newDetailsByPotentialId(newDetailsByPotentialId)
                                .build();

                log.info(
                                "[measure-capture] POTENTIAL AFTER source=executionSave measureId={} requesterId={} dbActiveCount={} snapshotPotentialCount={} potentialIds={} detailRowCount={} hasSnapshotDiff={}",
                                nodeMeasureId,
                                userId,
                                activeAfter.size(),
                                newPotentialById.size(),
                                sortedLongIds(newPotentialById.keySet().stream()),
                                detailRowCount(newDetailsByPotentialId),
                                snapshots.hasPotentialOrDetailChanges());

                // 8. NodeMeasurePotentialHistoryRecorder.recordHistory() → Before/After 비교 후 변경분만 이력 저장
                potentialHistoryRecorder.recordHistory(snapshots, userId, now);
        }

        private static int detailRowCount(Map<Long, List<MeasurePotentialDetail>> byPotentialId) {
                if (byPotentialId == null || byPotentialId.isEmpty()) {
                        return 0;
                }
                return byPotentialId.values().stream().mapToInt(list -> list != null ? list.size() : 0).sum();
        }

        private static String sortedLongIds(Stream<Long> ids) {
                return ids.filter(Objects::nonNull).sorted().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
        }

        private static final String OTHERS_KPIS_CHILD_CODE = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();

        /**
         * {@link #validateNoDuplicateAccountCodes} 와 동일 규칙으로, 한 실행 Potential(헤더)을 식별하는 키.
         * AC0052는 이름(null은 빈 문자열로 통일)까지 포함해 자식 행을 구분한다.
         */
        private static String accountDedupeKey(MeasurePotential p) {
                String code = p.getMeasureAccountCode();
                if (OTHERS_KPIS_CHILD_CODE.equals(code)) {
                        return OTHERS_KPIS_CHILD_CODE + "\u0001" + (p.getMeasureAccountName() != null ? p.getMeasureAccountName() : "");
                }
                return code != null ? code : "";
        }

        private static String accountDedupeKey(SavePotentialExecutionItemRequest item) {
                String code = item.getMeasureAccountCode();
                if (OTHERS_KPIS_CHILD_CODE.equals(code)) {
                        return OTHERS_KPIS_CHILD_CODE + "\u0001"
                                        + (item.getMeasureAccountName() != null ? item.getMeasureAccountName() : "");
                }
                return code != null ? code : "";
        }

        /**
         * 저장 후 활성 목록 기준으로 중복 검증.
         * AC0052인 경우 measureAccountName 기준, 그 외는 measureAccountCode 기준으로 중복 여부 확인.
         */
        private void validateNoDuplicateAccountCodes(List<MeasurePotential> actives) {
                boolean hasDuplicate = actives.stream()
                        .collect(Collectors.groupingBy(p ->
                                OTHERS_KPIS_CHILD_CODE.equals(p.getMeasureAccountCode())
                                        ? p.getMeasureAccountName()
                                        : p.getMeasureAccountCode(),
                                Collectors.counting()))
                        .values().stream()
                        .anyMatch(count -> count > 1);
                if (hasDuplicate) {
                        throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE);
                }
        }

        /**
         * id가 없는 요청 항목: {@link MeasurePotential}·{@link MeasurePotentialDetail}을 신규 저장하고,
         * 생성된 potential/detail id를 요청 객체에 되돌려 넣는다. trackingId는 노드 내 최대값+1로 부여한다.
         */
        private MeasurePotential createPotentialExecution(NodeMeasure measure, SavePotentialExecutionItemRequest item,
                        String userId, LocalDateTime now) {
                MeasurePotential potential = new MeasurePotential();
                potential.setNodeMeasureId(measure.getId());
                potential.setMeasureAccountCode(item.getMeasureAccountCode());
                potential.setMeasureAccountName(item.getMeasureAccountName());
                potential.setIsActive(true);
                potential.setTrackingId(1); //TODO: 확인필요
                potential.setRegId(userId);
                potential.setRegDtm(now);
                potential.setUpdId(userId);
                potential.setUpdDtm(now);

                measurePotentialQueryPort.findMaxTrackingIdByNodeMeasureId(measure.getId()).ifPresent(maxTrackingId -> {
                        potential.setTrackingId(Math.max(potential.getTrackingId(), maxTrackingId) + 1);
                });

                MeasurePotential savedPotential = measurePotentialQueryPort.save(potential);

                MeasurePotentialDetail savedDetail = insertNewDetailRow(savedPotential.getId(), item, userId, now);
                item.setDetailId(savedDetail.getId());
                item.setId(savedPotential.getId());
                return savedPotential;
        }

        private MeasurePotentialDetail insertNewDetailRow(
                        Long measurePotentialId,
                        SavePotentialExecutionItemRequest item,
                        String userId,
                        LocalDateTime now) {
                MeasurePotentialDetail detail = new MeasurePotentialDetail();
                detail.setMeasurePotentialId(measurePotentialId);
                detail.setYear(item.getYear());
                detail.setAmountJan(item.getAmountJan());
                detail.setAmountFeb(item.getAmountFeb());
                detail.setAmountMar(item.getAmountMar());
                detail.setAmountApr(item.getAmountApr());
                detail.setAmountMay(item.getAmountMay());
                detail.setAmountJun(item.getAmountJun());
                detail.setAmountJul(item.getAmountJul());
                detail.setAmountAug(item.getAmountAug());
                detail.setAmountSep(item.getAmountSep());
                detail.setAmountOct(item.getAmountOct());
                detail.setAmountNov(item.getAmountNov());
                detail.setAmountDec(item.getAmountDec());
                detail.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(item));
                detail.setRegId(userId);
                detail.setRegDtm(now);
                detail.setUpdId(userId);
                detail.setUpdDtm(now);
                return measurePotentialDetailCommandPort.save(detail);
        }

        /**
         * 기존 Potential에 대해 요청의 detailId에 해당하는 월별 금액을 갱신한다.
         */
        private void processPotentialExecution(
                        MeasurePotential potential,
                        SavePotentialExecutionItemRequest item,
                        String userId,
                        LocalDateTime now) {

                List<MeasurePotentialDetail> originalDetails = measurePotentialDetailQueryPort
                                .findByMeasurePotentialId(potential.getId());

                final MeasurePotentialDetail originalDetail;
                if (item.getDetailId() != null) {
                        originalDetail = originalDetails.stream()
                                        .filter(d -> d.getId().equals(item.getDetailId()))
                                        .findFirst()
                                        .orElse(null);
                        if (originalDetail == null) {
                                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
                        }
                } else {
                        originalDetail = originalDetails.stream()
                                        .filter(d -> Objects.equals(d.getYear(), item.getYear()))
                                        .findFirst()
                                        .orElse(null);
                }

                applyPotentialHeaderUpdate(potential, item, userId, now);

                if (originalDetail != null) {
                        applyPotentialUpdateAndSave(originalDetail, item, userId, now);
                        item.setDetailId(originalDetail.getId());
                        return;
                }

                MeasurePotentialDetail saved = insertNewDetailRow(potential.getId(), item, userId, now);
                item.setDetailId(saved.getId());
        }

        /** 활성 목록 맵에서 id로 Potential을 찾지 못하면 INVALID_REQUEST */
        private MeasurePotential getValidPotential(Map<Long, MeasurePotential> map, Long id) {
                MeasurePotential potential = map.get(id);
                if (potential == null) {
                        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
                }
                return potential;
        }

        /** measureAccountCode 업데이트, AC0052인 경우 measureAccountName도 업데이트. */
        private void applyPotentialHeaderUpdate(
                        MeasurePotential potential,
                        SavePotentialExecutionItemRequest item,
                        String userId,
                        LocalDateTime now) {
                potential.setMeasureAccountCode(item.getMeasureAccountCode());
                if (OTHERS_KPIS_CHILD_CODE.equals(item.getMeasureAccountCode())) {
                        potential.setMeasureAccountName(item.getMeasureAccountName());
                }
                potential.setUpdId(userId);
                potential.setUpdDtm(now);
                measurePotentialQueryPort.save(potential);
        }

        /** 월별 금액·합계·수정자 반영 후 detail 저장. orig 또는 req가 null이면 아무 것도 하지 않는다. */
        private void applyPotentialUpdateAndSave(
                        MeasurePotentialDetail orig,
                        SavePotentialExecutionItemRequest req,
                        String userId,
                        LocalDateTime now) {

                if (orig != null && req != null) {
                        orig.setAmountJan(req.getAmountJan());
                        orig.setAmountFeb(req.getAmountFeb());
                        orig.setAmountMar(req.getAmountMar());
                        orig.setAmountApr(req.getAmountApr());
                        orig.setAmountMay(req.getAmountMay());
                        orig.setAmountJun(req.getAmountJun());
                        orig.setAmountJul(req.getAmountJul());
                        orig.setAmountAug(req.getAmountAug());
                        orig.setAmountSep(req.getAmountSep());
                        orig.setAmountOct(req.getAmountOct());
                        orig.setAmountNov(req.getAmountNov());
                        orig.setAmountDec(req.getAmountDec());
                        orig.setTotalAmount(PotentialMonthlyTotalUtil.sumMonthly(req));
                        orig.setUpdId(userId);
                        orig.setUpdDtm(now);
                        measurePotentialDetailCommandPort.save(orig);
                }
        }

        private Map<Long, List<MeasurePotentialDetail>> snapshotDetailsCopied(List<MeasurePotential> potentials) {
                if (potentials.isEmpty()) {
                        return Map.of();
                }
                List<Long> ids = potentials.stream().map(MeasurePotential::getId).toList();
                return MeasurePotentialSnapshotUtil.detailsGroupedByPotentialId(
                                measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(ids));
        }
}
