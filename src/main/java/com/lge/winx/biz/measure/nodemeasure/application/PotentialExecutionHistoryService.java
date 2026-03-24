package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialDetailHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialDetailSummaryResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PotentialExecutionHistoryService implements PotentialExecutionHistoryUseCase {

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    @Override
    public Page<PotentialHistoryItemResponse> getPotentialHistory(Long nodeMeasureId, Pageable pageable) {
        List<Long> potentialIds = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .map(MeasurePotential::getId)
                .toList();

        if (potentialIds.isEmpty()) {
            return Page.empty(pageable);
        }

        Page<MeasurePotentialHistory> historyPage = measurePotentialHistoryQueryPort
                .findHistoryByMeasurePotentialIds(potentialIds, pageable);

        List<Long> historyIds = historyPage.getContent().stream()
                .map(MeasurePotentialHistory::getId)
                .toList();

        Map<Long, List<MeasurePotentialDetailHistory>> detailsByHistoryId =
                measurePotentialHistoryQueryPort.findDetailsByHistoryIds(historyIds)
                        .stream()
                        .collect(Collectors.groupingBy(MeasurePotentialDetailHistory::getMeasurePotentialHistoryId));

        Set<Long> userIds = historyPage.getContent().stream()
                .map(MeasurePotentialHistory::getRegId)
                .filter(Objects::nonNull)
                .map(this::parseUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> userMap = userExistenceUseCase.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId,
                        user -> user.getName() != null ? user.getName() : String.valueOf(user.getId()),
                        (u1, u2) -> u1));

        Set<String> accountCodes = historyPage.getContent().stream()
                .map(MeasurePotentialHistory::getMeasureAccountCode)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<String, MeasureAccount> accountMap = lookUpCodeQueryPort.findMeasureAccountsByCodes(accountCodes);

        return historyPage.map(history -> toResponse(history, detailsByHistoryId, userMap, accountMap));
    }

    @Override
    public List<PotentialDetailHistoryItemResponse> getPotentialDetailHistory(Long potentialHistoryId) {
        String accountName = measurePotentialHistoryQueryPort.findByIdIn(List.of(potentialHistoryId))
                .stream().findFirst()
                .map(h -> lookUpCodeQueryPort.findMeasureAccountByCode(h.getMeasureAccountCode())
                        .map(a -> a.getName()).orElse(null))
                .orElse(null);

        return measurePotentialHistoryQueryPort.findDetailsByMeasurePotentialHistoryId(potentialHistoryId)
                .stream()
                .map(d -> PotentialDetailHistoryItemResponse.from(d, accountName))
                .collect(Collectors.toList());
    }

    private Long parseUserId(String regId) {
        try {
            return Long.valueOf(regId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private PotentialHistoryItemResponse toResponse(
            MeasurePotentialHistory history,
            Map<Long, List<MeasurePotentialDetailHistory>> detailsByHistoryId,
            Map<Long, String> userMap,
            Map<String, MeasureAccount> accountMap) {

        ComCodeResponse changeType = null;
        if (history.getPotentialChangeTypeCode() != null) {
            ComPotentialChangeTypeCode code = ComPotentialChangeTypeCode.fromCode(history.getPotentialChangeTypeCode());
            changeType = ComCodeResponse.builder()
                    .code(code.getCode())
                    .name(code.getName())
                    .build();
        }

        String modifiedBy = history.getRegId();
        if (modifiedBy != null) {
            Long userId = parseUserId(modifiedBy);
            if (userId != null && userMap.containsKey(userId)) {
                modifiedBy = userMap.get(userId);
            }
        }

        MeasureAccount account = history.getMeasureAccountCode() != null
                ? accountMap.get(history.getMeasureAccountCode()) : null;

        List<PotentialDetailSummaryResponse> details = detailsByHistoryId
                .getOrDefault(history.getId(), List.of())
                .stream()
                .map(PotentialDetailSummaryResponse::from)
                .collect(Collectors.toList());

        return PotentialHistoryItemResponse.builder()
                .historyId(history.getId())
                .version(history.getVersion())
                .trackingId(history.getTrackingId())
                .measureAccountCode(history.getMeasureAccountCode())
                .measureAccountName(account != null ? account.getName() : null)
                .potentialChangeType(changeType)
                .modifiedAt(history.getRegDtm())
                .modifiedBy(modifiedBy)
                .details(details)
                .build();
    }
}
