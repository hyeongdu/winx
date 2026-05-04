package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialDetailHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialDetailHistoryResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialHistoryItemResponse;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PotentialExecutionHistoryService implements PotentialExecutionHistoryUseCase {

    private final MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public Page<PotentialHistoryItemResponse> getPotentialHistory(Long nodeMeasureId, Pageable pageable) {
        NodeMeasure measure = nodeMeasureQueryPort
                .findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());

        List<MeasurePotentialHistory> allHistory = measurePotentialHistoryQueryPort
                .findAllHistoryByNodeMeasureId(nodeMeasureId);

        if (allHistory.isEmpty()) {
            return Page.empty(pageable);
        }

        Set<Long> userIds = allHistory.stream()
                .map(MeasurePotentialHistory::getRegId)
                .filter(Objects::nonNull)
                .map(this::parseUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> userMap = userExistenceUseCase.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId,
                        user -> user.getName() != null ? user.getName() : String.valueOf(user.getId()),
                        (u1, u2) -> u1));

        Set<String> accountCodeSet = allHistory.stream()
                .map(MeasurePotentialHistory::getMeasureAccountCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> accountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(accountCodeSet);

        List<Long> historyIds = allHistory.stream().map(MeasurePotentialHistory::getId).toList();
        Map<Long, List<MeasurePotentialDetailHistory>> detailRowsByHistoryId =
                measurePotentialHistoryQueryPort.findDetailsByHistoryIds(historyIds).stream()
                        .filter(d -> d.getMeasurePotentialHistoryId() != null)
                        .collect(Collectors.groupingBy(MeasurePotentialDetailHistory::getMeasurePotentialHistoryId));
        Map<Long, Integer> yearByHistoryId = new HashMap<>();
        for (Map.Entry<Long, List<MeasurePotentialDetailHistory>> e : detailRowsByHistoryId.entrySet()) {
            List<MeasurePotentialDetailHistory> rows = e.getValue();
            if (rows.size() == 1) {
                yearByHistoryId.put(e.getKey(), rows.get(0).getYear());
            } else {
                yearByHistoryId.put(e.getKey(), null);
            }
        }

        List<PotentialHistoryItemResponse> allResponses = new ArrayList<>(
                allHistory.stream()
                        .collect(Collectors.groupingBy(
                                MeasurePotentialHistory::getVersion,
                                LinkedHashMap::new,
                                Collectors.toList()))
                        .entrySet().stream()
                        .sorted(Map.Entry.<Integer, List<MeasurePotentialHistory>>comparingByKey().reversed())
                        .map(entry -> toGroupedResponse(entry.getValue(), userMap, accountMap, yearByHistoryId))
                        .toList());

        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), allResponses.size());
        if (start >= allResponses.size()) {
            return Page.empty(pageable);
        }
        return new PageImpl<>(allResponses.subList(start, end), pageable, allResponses.size());
    }

    @Override
    public List<PotentialDetailHistoryResponse> getPotentialDetailHistory(Long potentialId) {
        List<MeasurePotentialHistory> histories = measurePotentialHistoryQueryPort
                .findAllByMeasurePotentialId(potentialId);
        Long nodeMeasureId = histories.isEmpty()
                ? measurePotentialQueryPort
                        .findById(potentialId)
                        .map(MeasurePotential::getNodeMeasureId)
                        .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND))
                : histories.get(0).getNodeMeasureId();
        NodeMeasure measure = nodeMeasureQueryPort
                .findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());
        return mapHistoriesToDetailResponses(histories);
    }

    @Override
    public List<PotentialDetailHistoryResponse> getPotentialHistoryDetailByNodeMeasureAndVersion(
            Long nodeMeasureId, int version) {
        NodeMeasure measure = nodeMeasureQueryPort
                .findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());

        List<MeasurePotentialHistory> histories = measurePotentialHistoryQueryPort
                .findAllByNodeMeasureIdAndVersion(nodeMeasureId, version);
        return mapHistoriesToDetailResponses(histories);
    }

    private List<PotentialDetailHistoryResponse> mapHistoriesToDetailResponses(List<MeasurePotentialHistory> histories) {
        if (histories.isEmpty()) {
            return List.of();
        }

        List<Long> historyIds = histories.stream().map(MeasurePotentialHistory::getId).toList();

        Map<Long, List<MeasurePotentialDetailHistory>> detailsByHistoryId =
                measurePotentialHistoryQueryPort.findDetailsByHistoryIds(historyIds)
                        .stream()
                        .collect(Collectors.groupingBy(MeasurePotentialDetailHistory::getMeasurePotentialHistoryId));

        Set<Long> userIds = histories.stream()
                .map(MeasurePotentialHistory::getRegId)
                .filter(Objects::nonNull)
                .map(this::parseUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> userMap = userExistenceUseCase.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId,
                        user -> user.getName() != null ? user.getName() : String.valueOf(user.getId()),
                        (u1, u2) -> u1));

        Set<String> accountCodeSet = histories.stream()
                .map(MeasurePotentialHistory::getMeasureAccountCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> accountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(accountCodeSet);

        return histories.stream()
                .map(h -> toDetailHistoryResponse(h, detailsByHistoryId, userMap, accountMap))
                .collect(Collectors.toList());
    }

    private PotentialDetailHistoryResponse toDetailHistoryResponse(
            MeasurePotentialHistory history,
            Map<Long, List<MeasurePotentialDetailHistory>> detailsByHistoryId,
            Map<Long, String> userMap,
            Map<String, MeasureAccount> accountMap) {

        ComPotentialChangeTypeCode code = (history.getVersion() != null && history.getVersion() == 0)
                ? ComPotentialChangeTypeCode.INITIAL_REGISTRATION
                : ComPotentialChangeTypeCode.UPDATE;
        ComCodeResponse changeType = ComCodeResponse.builder()
                .code(code.getCode())
                .name(code.getName())
                .build();

        String modifiedBy = history.getRegId();
        if (modifiedBy != null) {
            Long userId = parseUserId(modifiedBy);
            if (userId != null && userMap.containsKey(userId)) {
                modifiedBy = userMap.get(userId);
            }
        }

        String accountName = resolveAccountName(history, accountMap);

        List<PotentialDetailHistoryItemResponse> details = detailsByHistoryId
                .getOrDefault(history.getId(), List.of())
                .stream()
                .map(d -> PotentialDetailHistoryItemResponse.from(d, accountName))
                .collect(Collectors.toList());

        return PotentialDetailHistoryResponse.builder()
                .historyId(history.getId())
                .measurePotentialId(history.getMeasurePotentialId())
                .version(history.getVersion())
                .potentialChangeType(changeType)
                .modifiedAt(history.getRegDtm())
                .modifiedBy(modifiedBy)
                .accountName(accountName)
                .currency(history.getCurrencyCode())
                .isChanged(snapshotChanged(history))
                .details(details)
                .build();
    }

    private static final String ETC_ACCOUNT_CODE = "AC0052";

    private String resolveAccountName(MeasurePotentialHistory history, Map<String, MeasureAccount> accountMap) {
        String code = history.getMeasureAccountCode();
        if (code == null) {
            return null;
        }
        MeasureAccount account = accountMap.get(code);
        String baseName = account != null ? account.getName() : code;
        if (ETC_ACCOUNT_CODE.equals(code) && history.getMeasureAccountName() != null) {
            return baseName + ":" + history.getMeasureAccountName();
        }
        return baseName;
    }

    private Long parseUserId(String regId) {
        try {
            return Long.valueOf(regId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private PotentialHistoryItemResponse toGroupedResponse(
            List<MeasurePotentialHistory> group,
            Map<Long, String> userMap,
            Map<String, MeasureAccount> accountMap,
            Map<Long, Integer> yearByHistoryId) {

        List<MeasurePotentialHistory> ordered = group.stream()
                .sorted(Comparator
                        .comparing(MeasurePotentialHistory::getMeasurePotentialId, Comparator.nullsLast(Long::compareTo))
                        .thenComparing(MeasurePotentialHistory::getId, Comparator.nullsLast(Long::compareTo)))
                .toList();

        MeasurePotentialHistory first = ordered.get(0);

        ComPotentialChangeTypeCode code = (first.getVersion() != null && first.getVersion() == 0)
                ? ComPotentialChangeTypeCode.INITIAL_REGISTRATION
                : ComPotentialChangeTypeCode.UPDATE;
        ComCodeResponse changeType = ComCodeResponse.builder()
                .code(code.getCode())
                .name(code.getName())
                .build();

        String modifiedBy = first.getRegId();
        if (modifiedBy != null) {
            Long userId = parseUserId(modifiedBy);
            if (userId != null && userMap.containsKey(userId)) {
                modifiedBy = userMap.get(userId);
            }
        }

        List<PotentialHistoryItemResponse.AccountCodeItem> accountCodes = ordered.stream()
                .map(h -> PotentialHistoryItemResponse.AccountCodeItem.builder()
                        .historyId(h.getId())
                        .measurePotentialId(h.getMeasurePotentialId())
                        .year(yearByHistoryId.get(h.getId()))
                        .accountName(resolveAccountName(h, accountMap))
                        .isChanged(snapshotChanged(h))
                        .build())
                .collect(Collectors.toList());

        Long representativeHistoryId = ordered.size() == 1 ? first.getId() : null;

        return PotentialHistoryItemResponse.builder()
                .historyId(representativeHistoryId)
                .version(first.getVersion())
                .trackingId(null)
                .measureAccountCode(null)
                .measureAccountName(null)
                .potentialChangeType(changeType)
                .modifiedAt(first.getRegDtm())
                .modifiedBy(modifiedBy)
                .details(null)
                .accountCodes(accountCodes)
                .build();
    }

    /** 헤더에 저장된 스냅샷 단위 변경 여부 (금액·연도·계정 등). */
    private static boolean snapshotChanged(MeasurePotentialHistory h) {
        return Boolean.TRUE.equals(h.getIsChanged())
                || Boolean.TRUE.equals(h.getIsChangedMeasureAccountCode())
                || Boolean.TRUE.equals(h.getIsChangedMeasureAccountName());
    }
}
