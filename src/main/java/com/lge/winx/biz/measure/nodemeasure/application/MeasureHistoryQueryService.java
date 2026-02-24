package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureHistoryQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.*;
import com.lge.winx.biz.measure.shared.persistence.port.*;

import com.lge.winx.common.enums.ComMeasureLogTargetCode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureHistoryQueryService implements MeasureHistoryQueryUseCase {

    private final MeasureLogQueryPort measureLogQueryPort;
    private final NodeMeasureHistoryQueryPort nodeMeasureHistoryQueryPort;
    private final MeasureTaskHistoryQueryPort measureTaskHistoryQueryPort;
    private final MeasurePotentialHistoryQueryPort measurePotentialHistoryQueryPort;
    private final UserQueryPort userQueryPort;

    @Override
    public Page<MeasureHistoryItemResponse> getMeasureHistory(Long nodeMeasureId, MeasureHistorySearchRequest request) {

        int page = request.getPage() != null ? request.getPage() : 0;
        int size = request.getSize() != null ? request.getSize() : 20;

        Sort jpaSort = Sort.unsorted();
        if (request.getSort() != null && !request.getSort().isEmpty()) {
            String[] sortParams = request.getSort().split(",");
            if (sortParams.length == 2) {
                Direction direction = sortParams[1].trim().equalsIgnoreCase("desc") ? Direction.DESC : Direction.ASC;
                jpaSort = Sort.by(direction, sortParams[0].trim());
            } else if (sortParams.length == 1) {
                jpaSort = Sort.by(Direction.ASC, sortParams[0].trim());
            }
        }

        PageRequest pageRequest = PageRequest.of(page, size, jpaSort);

        // 1. MeasureLog 페이징 조회
        Page<MeasureLog> logsPage = measureLogQueryPort.searchMeasureLogs(nodeMeasureId, request, pageRequest);
        List<MeasureLog> logs = logsPage.getContent();

        if (logs.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageRequest, logsPage.getTotalElements());
        }

        // 2. targetCode 별 ref_history_id 그룹핑
        Map<String, List<Long>> targetToRefIdsMap = logs.stream()
                .filter(log -> log.getRefHistoryId() != null)
                .collect(Collectors.groupingBy(
                        MeasureLog::getMeasureLogTargetCode,
                        Collectors.mapping(MeasureLog::getRefHistoryId, Collectors.toList())));

        // 3. 각 Target 별로 IN 쿼리를 통한 O(1) History 데이터 조회
        Map<Long, NodeMeasureHistory> measureHistoryMap = checkAndFetchMeasureHistory(targetToRefIdsMap);
        Map<Long, MeasureTaskHistory> taskHistoryMap = checkAndFetchTaskHistory(targetToRefIdsMap);
        Map<Long, MeasurePotentialHistory> potentialHistoryMap = checkAndFetchPotentialHistory(targetToRefIdsMap);

        // 4. 작성자 정보 조회를 위해 userId 수집 및 조회
        List<String> regIds = logs.stream().map(MeasureLog::getRegId).filter(Objects::nonNull).distinct().toList();
        // Since User ID in User Entity is Long but RegId is String, handle parsing...
        // Wait, User doesn't have loginId directly? Let me map directly by ID or Name
        // if possible.
        // Assuming regId = user's ID as String but user repository uses Long
        Map<String, User> userMap = fetchUsers(regIds);

        // 5. 조합 (조립)
        List<MeasureHistoryItemResponse> content = logs.stream().map(log -> {
            String roleMapping = "-";
            String regName = log.getRegId();
            User user = userMap.get(log.getRegId());
            if (user != null) {
                regName = user.getName() != null ? user.getName() : user.getRegId();
            }

            return MeasureHistoryItemResponse.builder()
                    .logId(log.getId())
                    .regDtm(log.getRegDtm())
                    .measureLevelCode(log.getMeasureLevelCode())
                    .historyTypeLabel(log.getMeasureLogTypeCode()) // Can be mapped to Enum message
                    .description(generateDescription(log, measureHistoryMap, taskHistoryMap, potentialHistoryMap))
                    .regName(regName)
                    .regRole(roleMapping)
                    .comment("기획필요")
                    .build();
        }).collect(Collectors.toList());

        return new PageImpl<>(content, pageRequest, logsPage.getTotalElements());
    }

    private Map<Long, NodeMeasureHistory> checkAndFetchMeasureHistory(Map<String, List<Long>> map) {
        List<Long> ids = map.getOrDefault(ComMeasureLogTargetCode.MEASURE.getCode(), Collections.emptyList());
        if (ids.isEmpty())
            return Collections.emptyMap();
        return nodeMeasureHistoryQueryPort.findByIdIn(ids).stream()
                .collect(Collectors.toMap(NodeMeasureHistory::getId, h -> h, (h1, h2) -> h1));
    }

    private Map<Long, MeasureTaskHistory> checkAndFetchTaskHistory(Map<String, List<Long>> map) {
        List<Long> ids = map.getOrDefault(ComMeasureLogTargetCode.TASK.getCode(), Collections.emptyList());
        if (ids.isEmpty())
            return Collections.emptyMap();
        return measureTaskHistoryQueryPort.findByIdIn(ids).stream()
                .collect(Collectors.toMap(MeasureTaskHistory::getId, h -> h, (h1, h2) -> h1));
    }

    private Map<Long, MeasurePotentialHistory> checkAndFetchPotentialHistory(Map<String, List<Long>> map) {
        List<Long> ids = map.getOrDefault(ComMeasureLogTargetCode.POTENTIAL.getCode(), Collections.emptyList());
        if (ids.isEmpty())
            return Collections.emptyMap();
        return measurePotentialHistoryQueryPort.findByIdIn(ids).stream()
                .collect(Collectors.toMap(MeasurePotentialHistory::getId, h -> h, (h1, h2) -> h1));
    }

    private Map<String, User> fetchUsers(List<String> regIds) {
        List<Long> userIds = regIds.stream()
                .map(id -> {
                    try {
                        return Long.parseLong(id);
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(Objects::nonNull).distinct().toList();

        if (userIds.isEmpty())
            return Collections.emptyMap();

        return userQueryPort.findAllById(userIds).stream()
                .collect(Collectors.toMap(u -> String.valueOf(u.getId()), u -> u, (u1, u2) -> u1));
    }

    private String generateDescription(MeasureLog log,
            Map<Long, NodeMeasureHistory> measureHistoryMap,
            Map<Long, MeasureTaskHistory> taskHistoryMap,
            Map<Long, MeasurePotentialHistory> potentialHistoryMap) {
        if (log.getRefHistoryId() == null)
            return "상세 내역 없음";

        if (ComMeasureLogTargetCode.TASK.getCode().equals(log.getMeasureLogTargetCode())) {
            MeasureTaskHistory th = taskHistoryMap.get(log.getRefHistoryId());
            if (th != null) {
                return "Task명: " + (th.getAction() != null ? th.getAction() : "-");
            }
        } else if (ComMeasureLogTargetCode.POTENTIAL.getCode().equals(log.getMeasureLogTargetCode())) {
            MeasurePotentialHistory ph = potentialHistoryMap.get(log.getRefHistoryId());
            if (ph != null) {
                return "Potential 계정: " + (ph.getMeasureAccountName() != null ? ph.getMeasureAccountName() : "-");
            }
        } else if (ComMeasureLogTargetCode.MEASURE.getCode().equals(log.getMeasureLogTargetCode())) {
            NodeMeasureHistory mh = measureHistoryMap.get(log.getRefHistoryId());
            if (mh != null) {
                return "상세 변경 발생 (Version " + mh.getVersion() + ")";
            }
        }
        return "상세 이력 내용 조회";
    }
}
