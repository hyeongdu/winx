package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialHistory;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialHistoryQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.enums.ComPotentialChangeTypeCode;
import com.querydsl.core.Tuple;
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

import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialDetailHistory.measurePotentialDetailHistory;
import static com.lge.winx.biz.measure.shared.persistence.entity.QMeasurePotentialHistory.measurePotentialHistory;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PotentialExecutionHistoryService implements PotentialExecutionHistoryUseCase {

    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;

    @Override
    public Page<PotentialHistoryItemResponse> getPotentialHistory(Long nodeMeasureId, Pageable pageable) {
        List<Long> potentialIds = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .map(MeasurePotential::getId)
                .toList();

        if (potentialIds.isEmpty()) {
            return Page.empty(pageable);
        }

        Page<Tuple> historyPage = measurePotentialHistoryQueryPort
                .findHistoryWithDetailByMeasurePotentialIds(potentialIds, pageable);

        Set<Long> userIds = historyPage.getContent().stream()
                .map(tuple -> tuple.get(measurePotentialHistory))
                .filter(Objects::nonNull)
                .map(MeasurePotentialHistory::getRegId)
                .filter(Objects::nonNull)
                .map(this::parseUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, String> userMap = userExistenceUseCase.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getIfUserId,
                        user -> user.getUserName() != null ? user.getUserName() : String.valueOf(user.getIfUserId()),
                        (u1, u2) -> u1));

        return historyPage.map(tuple -> toResponse(tuple, userMap));
    }

    private Long parseUserId(String regId) {
        try {
            return Long.valueOf(regId);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private PotentialHistoryItemResponse toResponse(Tuple tuple, Map<Long, String> userMap) {
        MeasurePotentialHistory history = tuple.get(measurePotentialHistory);
        MeasurePotentialDetailHistory detailHistory = tuple.get(measurePotentialDetailHistory);

        ComCodeResponse changeType = null;
        if (history != null && history.getPotentialChangeTypeCode() != null) {
            ComPotentialChangeTypeCode code = ComPotentialChangeTypeCode.fromCode(history.getPotentialChangeTypeCode());
            changeType = ComCodeResponse.builder()
                    .code(code.getCode())
                    .name(code.getName())
                    .build();
        }

        String modifiedBy = history != null ? history.getRegId() : null;
        if (modifiedBy != null) {
            Long userId = parseUserId(modifiedBy);
            if (userId != null && userMap.containsKey(userId)) {
                modifiedBy = userMap.get(userId);
            }
        }

        PotentialHistoryItemResponse.PotentialHistoryItemResponseBuilder builder = PotentialHistoryItemResponse
                .builder()
                .version(history != null ? history.getVersion() : null)
                .trackingId(history != null ? history.getTrackingId() : null)
                .measureAccountCode(history != null ? history.getMeasureAccountCode() : null)
                .measureAccountName(history != null ? history.getMeasureAccountName() : null)
                .potentialChangeType(changeType)
                .modifiedAt(history != null ? history.getRegDtm() : null)
                .modifiedBy(modifiedBy);

        if (detailHistory != null) {
            builder.year(detailHistory.getYear())
                    .amountJan(detailHistory.getAmountJan())
                    .amountFeb(detailHistory.getAmountFeb())
                    .amountMar(detailHistory.getAmountMar())
                    .amountApr(detailHistory.getAmountApr())
                    .amountMay(detailHistory.getAmountMay())
                    .amountJun(detailHistory.getAmountJun())
                    .amountJul(detailHistory.getAmountJul())
                    .amountAug(detailHistory.getAmountAug())
                    .amountSep(detailHistory.getAmountSep())
                    .amountOct(detailHistory.getAmountOct())
                    .amountNov(detailHistory.getAmountNov())
                    .amountDec(detailHistory.getAmountDec())
                    .totalAmount(detailHistory.getTotalAmount())
                    .isChangedJan(detailHistory.getIsChangedJan())
                    .isChangedFeb(detailHistory.getIsChangedFeb())
                    .isChangedMar(detailHistory.getIsChangedMar())
                    .isChangedApr(detailHistory.getIsChangedApr())
                    .isChangedMay(detailHistory.getIsChangedMay())
                    .isChangedJun(detailHistory.getIsChangedJun())
                    .isChangedJul(detailHistory.getIsChangedJul())
                    .isChangedAug(detailHistory.getIsChangedAug())
                    .isChangedSep(detailHistory.getIsChangedSep())
                    .isChangedOct(detailHistory.getIsChangedOct())
                    .isChangedNov(detailHistory.getIsChangedNov())
                    .isChangedDec(detailHistory.getIsChangedDec())
                    .isChangedTotalAmount(detailHistory.getIsChangedTotalAmount());
        }

        return builder.build();
    }
}
