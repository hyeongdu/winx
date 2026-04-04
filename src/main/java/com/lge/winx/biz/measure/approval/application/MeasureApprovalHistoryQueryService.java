package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryQueryResult;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryRowDto;
import com.lge.winx.biz.measure.approval.application.dto.ApproverInfoDto;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.enums.MeasureApproverRole;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalHistoryQueryPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComCodeGroup;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.account.user.enums.Role;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * measure + level별 승인 이력 조회 Use Case 구현.
 * <p>
 * Port에서 조회·단순 매핑 결과({@link ApprovalHistoryQueryResult})를 받은 뒤,
 * 애플리케이션 레이어에서 사용자 보강(이름/직책), 행위자 역할 해석(actorRoleCode/actorRoleName),
 * 승인 로그 유형 명칭(approvalLogTypeName)을 채워 {@link ApprovalHistoryItemDto} 목록으로 반환한다.
 * approvalLogTypeName은 lang에 따라 com_code의 name(한글) 또는 name_en(영문)으로 조회한다.
 */
@Service
@RequiredArgsConstructor
public class MeasureApprovalHistoryQueryService implements MeasureApprovalHistoryQueryUseCase {

    private final MeasureApprovalHistoryQueryPort measureApprovalHistoryQueryPort;
    private final UserQueryPort userQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    /**
     * measureId와 from 레벨(measureLevelCode)로 해당 레벨의 승인 이력 전체를 조회하여 DTO 목록으로 반환.
     * <p>
     * 1) Port로 이력 행(rows) + approverMap 조회<br>
     * 2) 행위자(actorId = reg_id) 사용자 ID 수집 후 일괄 조회하여 userMap 구성<br>
     * 3) 각 행을 DTO로 변환(사용자 이름/직책, 행위자 역할 보강)<br>
     * 4) approval_log_type_code에 대한 명칭(한글/영문) 매핑 후 반환
     *
     * @param nodeMeasureId    node_measure.id
     * @param measureLevelCode from_measure_level_code (해당 레벨 기준 이력 조회)
     * @param lang             명칭 언어(com_code name / name_en)
     * @return 승인 이력 DTO 목록 (reg_dtm 순)
     */
    @Override
    public List<ApprovalHistoryItemDto> getApprovalHistoryByMeasureAndLevel(Long nodeMeasureId,
                                                                            String measureLevelCode,
                                                                            String lang) {
        // 1) Port: node_measure + from 레벨 기준 이력 행·승인자 맵 조회
        ApprovalHistoryQueryResult result = measureApprovalHistoryQueryPort
                .findApprovalHistoryByMeasureIdAndFromLevel(nodeMeasureId, measureLevelCode);
        if (result.getRows().isEmpty()) {
            return List.of();
        }

        // 2) 행위자(reg_id) 문자열 → Long 사용자 ID 수집·중복 제거 (N+1 방지용 키 목록)
        List<Long> actorUserIds = result.getRows().stream()
                .map(ApprovalHistoryRowDto::getActorId)
                .filter(id -> id != null && !id.isBlank())
                .distinct()
                .map(this::parseUserId)
                .filter(id -> id != null)
                .distinct()
                .toList();
        // 3) 사용자 일괄 조회 → id → User (toApprovalHistoryItemDto에서 actorName, actorPosition 보강)
        Map<Long, User> userMap = actorUserIds.isEmpty() ? Map.of()
                : userQueryPort.findAllById(actorUserIds).stream()
                        .collect(Collectors.toMap(User::getId, u -> u, (a, b) -> a));

        // 4) 행 단위 DTO 변환(역할 해석·사용자 보강은 toApprovalHistoryItemDto 내부)
        List<ApprovalHistoryItemDto> list = result.getRows().stream()
                .map(row -> toApprovalHistoryItemDto(row, result.getApproverMap(), userMap))
                .toList();

        // 5) 공통코드: approval_log_type_code → 표시명(lang 반영)
        Map<String, String> logTypeCodeToName = new HashMap<>();
        comCodeQueryUseCase.getCodesByGroupCode(ComCodeGroup.APPROVAL_LOG_TYPE_CODE.getGroupCode(), lang)
                .forEach(c -> logTypeCodeToName.put(c.getCode(), c.getName()));
        list.forEach(dto -> dto.setApprovalLogTypeName(logTypeCodeToName.get(dto.getApprovalLogTypeCode())));

        // 6) 공통코드: approval_type_code → 표시명; com_code 미등록 시 ComApprovalTypeCode enum으로 보완
        Map<String, String> approvalTypeCodeToName = new HashMap<>();
        comCodeQueryUseCase.getCodesByGroupCode(ComCodeGroup.APPROVAL_TYPE_CODE.getGroupCode(), lang)
                .forEach(c -> approvalTypeCodeToName.put(c.getCode(), c.getName()));
        list.forEach(dto -> dto.setApprovalTypeCodeName(
                approvalTypeCodeToName.containsKey(dto.getApprovalTypeCode())
                        ? approvalTypeCodeToName.get(dto.getApprovalTypeCode())
                        : resolveApprovalTypeNameFromEnum(dto.getApprovalTypeCode(), lang)));
        return list;
    }

    /**
     * 이력 행 1건을 ApprovalHistoryItemDto로 변환.
     * 사용자 Map에서 이름/직책 보강, approverMap과 toLevelCode로 행위자 역할(code/name) 해석 후 빌드.
     */
    private ApprovalHistoryItemDto toApprovalHistoryItemDto(ApprovalHistoryRowDto row,
                                                           Map<Long, ApproverInfoDto> approverMap,
                                                           Map<Long, User> userMap) {
        Long userId = parseUserId(row.getActorId());
        User user = userId != null ? userMap.get(userId) : null;
        ActorRoleResult actorRole = resolveActorRole(row, approverMap);
        return ApprovalHistoryItemDto.builder()
                .approvalLogTypeCode(row.getApprovalLogTypeCode())
                .comment(row.getComment())
                .actorId(row.getActorId())
                .actorName(user != null ? user.getName() : null)
                .actorPosition(user != null ? user.getPositionCode() : null)
                .regDtm(row.getRegDtm())
                .measureLevelCode(row.getToLevelCode())
                .actorRoleCode(actorRole != null ? actorRole.code() : null)
                .actorRoleName(actorRole != null ? actorRole.name() : null)
                .approvalTypeCode(row.getApprovalTypeCode())
                .build();
    }

    /**
     * 이력 건의 행위자 역할(code, name) 결정.
     * <ul>
     *   <li>요청(REQUEST)·요청 취소(CANCELLED): Measure Owner (02 / Measure Owner)</li>
     *   <li>승인/재검토 등: measure_approver_id로 approverMap에서 approval_order 조회 후,
     *       to 레벨의 LevelApprovalProcess(IL1~IL4) 순차에서 해당 순서의 MeasureApproverRole(PMO, Module Leader 등) 반환</li>
     * </ul>
     *
     * @param row         이력 행 (approvalLogTypeCode, measureApproverId, toLevelCode 사용)
     * @param approverMap measure_approver_id → ApproverInfoDto(id, approvalOrder)
     * @return 역할 code/name, 해석 불가 시 null
     */
    private ActorRoleResult resolveActorRole(ApprovalHistoryRowDto row, Map<Long, ApproverInfoDto> approverMap) {
        String logType = row.getApprovalLogTypeCode();
        if (ComApprovalLogTypeCode.REQUEST.getCode().equals(logType)
                || ComApprovalLogTypeCode.CANCELLED.getCode().equals(logType)) {
            return new ActorRoleResult(Role.MEASURE_OWNER.getCode(), Role.MEASURE_OWNER.getName());
        }
        if (row.getMeasureApproverId() == null) {
            return null;
        }
        ApproverInfoDto approver = approverMap.get(row.getMeasureApproverId());
        LevelApprovalProcess process = LevelApprovalProcess.fromLevelCode(row.getToLevelCode());
        if (approver == null || process == null || approver.getApprovalOrder() == null) {
            return null;
        }
        int order = approver.getApprovalOrder();
        if (order < 1 || order > process.getSequence().size()) {
            return null;
        }
        MeasureApproverRole role = process.getSequence().get(order - 1);
        return new ActorRoleResult(role.getRoleCode(), role.getDisplayName());
    }

    /**
     * reg_id(행위자 ID 문자열)가 Long 사용자 ID인 경우 파싱하여 반환, 아니면 null.
     */
    private Long parseUserId(String regId) {
        if (regId == null || regId.isBlank()) return null;
        try {
            return Long.parseLong(regId.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * approval_type_code가 com_code에 없을 때 enum 기준 명칭 반환 (lang에 따라 name/nameEn).
     */
    private static String resolveApprovalTypeNameFromEnum(String approvalTypeCode, String lang) {
        if (approvalTypeCode == null || approvalTypeCode.isBlank()) return null;
        try {
            ComApprovalTypeCode type = ComApprovalTypeCode.fromCode(approvalTypeCode);
            return "en".equalsIgnoreCase(lang) ? type.getNameEn() : type.getName();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /** 행위자 역할 해석 결과 (Role.code, Role.name 또는 displayName) */
    private record ActorRoleResult(String code, String name) {}
}
