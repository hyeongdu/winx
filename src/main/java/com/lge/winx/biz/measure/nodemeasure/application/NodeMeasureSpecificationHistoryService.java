package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.UserRefResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationHistoryUseCase;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.biz.measure.shared.persistence.repository.query.NodeMeasureSpecificationHistoryQueryRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class NodeMeasureSpecificationHistoryService implements NodeMeasureSpecificationHistoryUseCase {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMeasureSpecificationHistoryQueryRepository nodeMeasureSpecificationHistoryQueryRepository;
    private final UserQueryPort userQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public Page<SpecificationHistoryItemResponse> getHistory(Long id, String lang, Pageable pageable) {
        if (id == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        var measure = nodeMeasureRepository.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());

        Page<SpecificationHistoryItemResponse> page = nodeMeasureSpecificationHistoryQueryRepository.findSpecificationHistory(
                        id, pageable)
                .map(item -> {
                    item.setMeasureTypeCode(measure.getMeasureTypeCode());
                    item.setPeriodStart(measure.getStartYear());
                    item.setPeriodEnd(measure.getEndYear());
                    return item;
                });

        var userIds = page.getContent().stream()
                .flatMap(item -> java.util.stream.Stream.of(item.getModuleLeaderId(), item.getModuleControllerId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Long, String> userNameMap = userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        List<Long> updatedByIds = page.getContent().stream()
                .map(SpecificationHistoryItemResponse::getUpdatedBy)
                .filter(Objects::nonNull)
                .map(Long::parseLong)
                .distinct()
                .toList();

        Map<Long, String> updatedByNameMap = userQueryPort.findAllById(updatedByIds).stream()
                .collect(Collectors.toMap(User::getId, User::getName, (a, b) -> a));

        page.getContent().forEach(item -> {
            item.setModuleLeader(toUserRef(item.getModuleLeaderId(), userNameMap));
            item.setModuleController(toUserRef(item.getModuleControllerId(), userNameMap));
            if (item.getUpdatedBy() != null) {
                item.setUpdatedBy(updatedByNameMap.getOrDefault(Long.parseLong(item.getUpdatedBy()), item.getUpdatedBy()));
            }
        });

//        log.debug("Result: {}", page.getContent());

        return page;
    }

    private UserRefResponse toUserRef(Long userId, Map<Long, String> userNameMap) {
        if (userId == null) {
            return null;
        }
        UserRefResponse ref = new UserRefResponse();
        ref.setId(userId);
        ref.setName(userNameMap.get(userId));
        return ref;
    }
}
