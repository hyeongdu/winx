package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.*;
import com.lge.winx.biz.measure.shared.persistence.port.*;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

import com.lge.winx.biz.lookup.api.dto.LookupCodeResponse;
import com.lge.winx.biz.lookup.application.port.LookUpCodeQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalHistoryQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalQueryPort;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.ComTaskStatusCode;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.*;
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
    private final MeasurePotentialDetailHistoryQueryPort measurePotentialDetailHistoryQueryPort;
    private final MeasureApprovalHistoryQueryPort measureApprovalHistoryQueryPort;
    private final MeasureApprovalQueryPort measureApprovalQueryPort;
    private final UserQueryPort userQueryPort;
    private final LookUpCodeQueryUseCase lookUpCodeQueryUseCase;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Override
    public Page<MeasureHistoryItemResponse> getMeasureHistory(Long nodeMeasureId, MeasureHistorySearchRequest request,
            Pageable pageable) {

        NodeMeasure measure = nodeMeasureQueryPort
                .findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + nodeMeasureId));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), nodeMeasureId);

        // 1. MeasureLog 페이징 조회
        Page<MeasureLog> logsPage = measureLogQueryPort.searchMeasureLogs(nodeMeasureId, request, pageable);
        List<MeasureLog> logs = logsPage.getContent();

        if (logs.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), pageable, logsPage.getTotalElements());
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
        Map<Long, List<MeasurePotentialDetailHistory>> potentialDetailHistoryMap = checkAndFetchPotentialDetailHistory(
                potentialHistoryMap.keySet());

        Map<Long, MeasureApprovalHistory> approvalHistoryMap = checkAndFetchApprovalHistory(targetToRefIdsMap);
        List<Long> approvalIds = approvalHistoryMap.values().stream()
                .map(MeasureApprovalHistory::getMeasureApprovalId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, MeasureApproval> approvalMap = checkAndFetchApproval(approvalIds);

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
                regName = user.getName() != null ? user.getName() : ""; // TODO :
            }

            String comment = extractComment(log, measureHistoryMap, taskHistoryMap, potentialHistoryMap,
                    approvalHistoryMap);

            String levelName = log.getMeasureLevelCode();
            if (levelName != null) {
                try {
                    levelName = com.lge.winx.common.enums.MeasureLevelCode.fromCode(levelName).getGateLevelName();
                } catch (IllegalArgumentException e) {
                    // Enum에 정의되지 않은 코드인 경우 기본값 유지
                }
            }

            String typeLabel = log.getMeasureLogTypeCode();
            if (typeLabel != null) {
                try {
                    typeLabel = com.lge.winx.common.enums.MeasureLogTypeCode.fromCode(typeLabel).getName();
                } catch (IllegalArgumentException e) {
                    // Enum에 정의되지 않은 코드인 경우 기본값 유지
                }
            }

            return MeasureHistoryItemResponse.builder()
                    .logId(log.getId())
                    .regDtm(log.getRegDtm())
                    .measureLevelCode(levelName)
                    .historyTypeLabel(typeLabel) // Can be mapped to Enum message
                    .version(log.getVersion())
                    .description(generateDescription(log, measureHistoryMap, taskHistoryMap, potentialHistoryMap,
                            potentialDetailHistoryMap,
                            approvalHistoryMap, approvalMap))
                    .regName(regName)
                    .regRole(roleMapping)
                    .regPosition("-") // TODO: 추후 직급 매핑 원천 데이터 추가 시 변경
                    .comment(comment)
                    .build();
        }).collect(Collectors.toList());

        return new PageImpl<>(content, pageable, logsPage.getTotalElements());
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

    private Map<Long, List<MeasurePotentialDetailHistory>> checkAndFetchPotentialDetailHistory(
            java.util.Set<Long> potentialHistoryIds) {
        if (potentialHistoryIds == null || potentialHistoryIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return measurePotentialDetailHistoryQueryPort
                .findByMeasurePotentialHistoryIdIn(new java.util.ArrayList<>(potentialHistoryIds))
                .stream()
                .collect(Collectors.groupingBy(MeasurePotentialDetailHistory::getMeasurePotentialHistoryId));
    }

    private Map<Long, MeasureApprovalHistory> checkAndFetchApprovalHistory(Map<String, List<Long>> map) {
        List<Long> ids = map.getOrDefault(ComMeasureLogTargetCode.APPROVAL.getCode(), Collections.emptyList());
        if (ids.isEmpty())
            return Collections.emptyMap();
        return measureApprovalHistoryQueryPort.findByIdIn(ids).stream()
                .collect(Collectors.toMap(MeasureApprovalHistory::getId, h -> h, (h1, h2) -> h1));
    }

    private Map<Long, MeasureApproval> checkAndFetchApproval(List<Long> ids) {
        if (ids == null || ids.isEmpty())
            return Collections.emptyMap();
        return measureApprovalQueryPort.findByIdIn(ids).stream()
                .collect(Collectors.toMap(MeasureApproval::getId, a -> a, (a1, a2) -> a1));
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

    private List<String> generateDescription(MeasureLog log,
            Map<Long, NodeMeasureHistory> measureHistoryMap,
            Map<Long, MeasureTaskHistory> taskHistoryMap,
            Map<Long, MeasurePotentialHistory> potentialHistoryMap,
            Map<Long, List<MeasurePotentialDetailHistory>> potentialDetailHistoryMap,
            Map<Long, MeasureApprovalHistory> approvalHistoryMap,
            Map<Long, MeasureApproval> approvalMap) {
        if (log.getRefHistoryId() == null)
            return List.of("상세 내역 없음");

        if (ComMeasureLogTargetCode.TASK.getCode().equals(log.getMeasureLogTargetCode())) {
            MeasureTaskHistory th = taskHistoryMap.get(log.getRefHistoryId());
            if (th != null) {
                List<String> list = new java.util.ArrayList<>();
                list.add("Task No: " + th.getMeasureTaskId());
                list.add("Version: " + th.getVersion());

                list.add("Action Plan: " + (th.getAction() != null ? th.getAction() : "-"));
                list.add("Issues & Remark: " + (th.getRemarks() != null ? th.getRemarks() : "-"));
                list.add("PLAN Start: " + (th.getPlanStartDate() != null ? th.getPlanStartDate() : "-"));
                list.add("PLAN End: " + (th.getPlanEndDate() != null ? th.getPlanEndDate() : "-"));
                list.add("Act/FC Start: " + (th.getStartDate() != null ? th.getStartDate() : "-"));
                list.add("Act/FC End: " + (th.getEndDate() != null ? th.getEndDate() : "-"));
                String statusName = th.getTaskStatusCode();
                try {
                    statusName = ComTaskStatusCode.fromCode(statusName).getName();
                } catch (Exception e) {
                }
                list.add("Status: " + statusName);
                return list;
            }
        } else if (ComMeasureLogTargetCode.POTENTIAL.getCode().equals(log.getMeasureLogTargetCode())) {
            MeasurePotentialHistory ph = potentialHistoryMap.get(log.getRefHistoryId());
            if (ph != null) {
                if (ph.getVersion() != null && ph.getVersion() == 0) {
                    return List.of("최초등록");
                } else {
                    List<String> list = new java.util.ArrayList<>();
                    List<MeasurePotentialDetailHistory> details = potentialDetailHistoryMap.getOrDefault(ph.getId(),
                            Collections.emptyList());
                    for (MeasurePotentialDetailHistory d : details) {
                        list.add("Year: " + d.getYear());
                        list.add("Total Amount: " + d.getTotalAmount());
                        list.add("Jan: " + d.getAmountJan());
                        list.add("Feb: " + d.getAmountFeb());
                        list.add("Mar: " + d.getAmountMar());
                        list.add("Apr: " + d.getAmountApr());
                        list.add("May: " + d.getAmountMay());
                        list.add("Jun: " + d.getAmountJun());
                        list.add("Jul: " + d.getAmountJul());
                        list.add("Aug: " + d.getAmountAug());
                        list.add("Sep: " + d.getAmountSep());
                        list.add("Oct: " + d.getAmountOct());
                        list.add("Nov: " + d.getAmountNov());
                        list.add("Dec: " + d.getAmountDec());
                    }
//                    if (list.isEmpty()) {
//                        list.add("변경 내역 없음");
//                    }
                    return list;
                }
            }
        } else if (ComMeasureLogTargetCode.MEASURE.getCode().equals(log.getMeasureLogTargetCode())) {
            NodeMeasureHistory mh = measureHistoryMap.get(log.getRefHistoryId());
            if (mh != null) {
                List<String> list = new java.util.ArrayList<>();
                String typeName = mh.getMeasureChangeTypeCode();
                try {
                    typeName = ComMeasureChangeTypeCode.fromCode(typeName).getName();
                } catch (Exception e) {
                }
//                list.add(typeName != null ? typeName : "수정");

                list.add("개요/목표: " + (mh.getDescription() != null ? mh.getDescription() : "-"));
                String level = mh.getMeasureLevelCode();
                try {
                    level = com.lge.winx.common.enums.MeasureLevelCode.fromCode(level).getGateLevelName();
                } catch (Exception e) {
                }
//                list.add("Level: " + level);
//                list.add("담당자 변경");
//                list.add("PMO 변경");
//                list.add("Module Controller 변경");
//                list.add("Module Leader 변경");
//                list.add("Board/Coach 변경");
//                list.add("활성화 여부: " + mh.getIsActive());
                // TODO: lang 하드코딩 - 추후 파라미터로 받도록 변경 필요
                String frequencyName = lookUpCodeQueryUseCase.getMeasureFrequency("ko").stream()
                        .filter(e -> e.getCode().equals(mh.getMeasureFrequencyCode()))
                        .map(LookupCodeResponse::getName)
                        .findFirst()
                        .orElse(mh.getMeasureFrequencyCode());
                String customizedName = lookUpCodeQueryUseCase.getMeasureCustomized("ko").stream()
                        .filter(e -> e.getCode().equals(mh.getMeasureCustomizedCode()))
                        .map(LookupCodeResponse::getName)
                        .findFirst()
                        .orElse(mh.getMeasureCustomizedCode());
                list.add("Frequency: " + (frequencyName != null ? frequencyName : ""));
                list.add("Customized: " + (customizedName != null ? customizedName : ""));
                list.add("Measure 설명: " + (mh.getDescription() != null ? mh.getDescription() : "-"));
//                list.add("OH Account: " + mh.getAssumptionOfMeasure());
                list.add("Measure 가정: " + (mh.getAssumptionOfMeasure() != null ? mh.getAssumptionOfMeasure() : "-"));
                return list;
            }
        } else if (ComMeasureLogTargetCode.APPROVAL.getCode().equals(log.getMeasureLogTargetCode())) {
            MeasureApprovalHistory ah = approvalHistoryMap.get(log.getRefHistoryId());
            if (ah != null && ah.getMeasureApprovalId() != null) {
                MeasureApproval a = approvalMap.get(ah.getMeasureApprovalId());
                if (a != null) {
                    String levelName = a.getMeasureLevelCode();
                    try {
                        levelName = com.lge.winx.common.enums.MeasureLevelCode.fromCode(levelName).getGateLevelName();
                    } catch (Exception e) {
                    }

                    String approvalLogTypeName = ah.getApprovalLogTypeCode();
                    try {
                        approvalLogTypeName = ComApprovalLogTypeCode.fromCode(approvalLogTypeName).getName();
                    } catch (Exception e) {
                    }

                    return List.of(levelName + " " + approvalLogTypeName);
                }
            }
        }
        return List.of("상세 이력 내용 조회");
    }

    private String extractComment(MeasureLog log,
            Map<Long, NodeMeasureHistory> measureHistoryMap,
            Map<Long, MeasureTaskHistory> taskHistoryMap,
            Map<Long, MeasurePotentialHistory> potentialHistoryMap,
            Map<Long, MeasureApprovalHistory> approvalHistoryMap) {
        if (log.getRefHistoryId() == null) {
            return null;
        }

        if (ComMeasureLogTargetCode.TASK.getCode().equals(log.getMeasureLogTargetCode())) {
            MeasureTaskHistory th = taskHistoryMap.get(log.getRefHistoryId());
            if (th != null) {
                return th.getRemarks(); // Task에는 remarks 필드가 존재함
            }
        } else if (ComMeasureLogTargetCode.APPROVAL.getCode().equals(log.getMeasureLogTargetCode())) {
            MeasureApprovalHistory ah = approvalHistoryMap.get(log.getRefHistoryId());
            if (ah != null) {
                return ah.getComment();
            }
        }
        // NodeMeasureHistory 및 MeasurePotentialHistory 에는 comment/remarks 속성이 없음
        return null;
    }
}
