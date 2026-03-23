package com.lge.winx.biz.syslog.application;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.syslog.api.dto.SystemLogListItemResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.enums.ComCodeGroup;
import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 시스템 로그 엔티티 목록을 사용자/Measure/ComCode 보강 후 {@link SystemLogListItemResponse} 목록으로 변환.
 * <p>
 * Query·Export 서비스에서 dependency로 주입해 공통 보강 로직만 담당.
 * </p>
 */
@Component
@RequiredArgsConstructor
public class SystemLogListItemEnricher {

    /** lang 미지정 시 사용할 기본 언어 (com_code 명칭, log_detail 선택) */
    private static final String DEFAULT_LANG = "ko";
    /** 등록자 ID가 이 값이면 사용자 조회 생략, 표시명 "시스템" 사용 */
    private static final String REG_ID_SYSTEM = "SYSTEM";

    private final ComCodeQueryUseCase comCodeQueryUseCase;
    private final UserQueryPort userQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    /**
     * 로그 엔티티 목록에 사용자명·직급·부서, Measure trackingId/명, 메뉴·액션 명칭을 보강해 응답 DTO 목록으로 변환.
     *
     * @param content 로그 엔티티 목록 (null/비어 있으면 빈 리스트 반환)
     * @param lang    ko/en (다국어 명칭·log_detail 선택, null/공백이면 {@link #DEFAULT_LANG})
     * @return 보강된 응답 DTO 목록 (content 순서 유지)
     */
    public List<SystemLogListItemResponse> enrich(List<SystemLog> content, String lang) {
        if (content == null || content.isEmpty()) {
            return List.of();
        }
        String langParam = lang != null && !lang.isBlank() ? lang.trim() : DEFAULT_LANG;

        // 메뉴/액션 타입 코드 → 표시명 (com_code, lang 기준)
        Map<String, String> menuCodeToName = comCodeQueryUseCase.getCodesByGroupCode(
                        ComCodeGroup.SYSTEM_LOG_MENU_TYPE_CODE.getGroupCode(), langParam).stream()
                .collect(Collectors.toMap(c -> c.getCode(), c -> c.getName() != null ? c.getName() : "", (a, b) -> a));
        Map<String, String> actionCodeToName = comCodeQueryUseCase.getCodesByGroupCode(
                        ComCodeGroup.SYSTEM_LOG_ACTION_TYPE_CODE.getGroupCode(), langParam).stream()
                .collect(Collectors.toMap(c -> c.getCode(), c -> c.getName() != null ? c.getName() : "", (a, b) -> a));

        // 이번 목록에 등장하는 regId(숫자만)·nodeMeasureId 수집 (SYSTEM 제외)
        List<Long> regIdLongs = content.stream()
                .map(SystemLog::getRegId)
                .filter(id -> id != null && !id.isBlank() && !REG_ID_SYSTEM.equalsIgnoreCase(id.trim()))
                .map(SystemLogListItemEnricher::parseLongOrNull)
                .filter(id -> id != null)
                .distinct()
                .toList();
        List<Long> measureIds = content.stream()
                .map(SystemLog::getNodeMeasureId)
                .filter(id -> id != null)
                .distinct()
                .toList();

        // 사용자·Measure 일괄 조회 (ID 기준)
        Map<Long, User> userById = regIdLongs.isEmpty() ? Map.of() : userQueryPort.findAllById(regIdLongs).stream()
                .collect(Collectors.toMap(User::getIfUserId, u -> u, (a, b) -> a));
        Map<Long, NodeMeasure> measureById = measureIds.isEmpty() ? Map.of() : nodeMeasureQueryPort.findAllById(measureIds).stream()
                .collect(Collectors.toMap(NodeMeasure::getId, m -> m, (a, b) -> a));

        // 직급/부서 코드 → 명칭 (com_code, lang 기준)
        Map<String, String> positionCodeToName = new HashMap<>();
        comCodeQueryUseCase.getCodesByGroupCode(ComCodeGroup.POSITION_CODE.getGroupCode(), langParam)
                .forEach(c -> positionCodeToName.put(c.getCode(), c.getName() != null ? c.getName() : ""));
        Map<String, String> departmentCodeToName = new HashMap<>();
        comCodeQueryUseCase.getCodesByGroupCode(ComCodeGroup.DEPARTMENT_CODE.getGroupCode(), langParam)
                .forEach(c -> departmentCodeToName.put(c.getCode(), c.getName() != null ? c.getName() : ""));

        // 엔티티별로 사용자/Measure/코드명 보강 후 DTO 생성
        return content.stream()
                .map(entity -> toResponse(entity, langParam, menuCodeToName, actionCodeToName,
                        userById, positionCodeToName, departmentCodeToName, measureById))
                .toList();
    }

    /**
     * 로그 엔티티 한 건을 응답 DTO로 변환.
     * regId → 사용자 이름/직급명/부서명, nodeMeasureId → trackingId/name 을 맵에서 조회해 채움.
     * regId가 {@link #REG_ID_SYSTEM}이면 이름만 "시스템"으로 설정.
     */
    private SystemLogListItemResponse toResponse(
            SystemLog entity,
            String lang,
            Map<String, String> menuCodeToName,
            Map<String, String> actionCodeToName,
            Map<Long, User> userById,
            Map<String, String> positionCodeToName,
            Map<String, String> departmentCodeToName,
            Map<Long, NodeMeasure> measureById) {
        String regName = null;
        String regPositionName = null;
        String regDepartmentName = null;
        // 등록자: SYSTEM → "시스템", 그 외 regId(Long)로 user 조회 후 이름/직급/부서
        if (entity.getRegId() != null) {
            if (REG_ID_SYSTEM.equalsIgnoreCase(entity.getRegId().trim())) {
                regName = SystemLogListItemResponse.SYSTEM_REG_NAME;
            } else {
                Long regIdLong = parseLongOrNull(entity.getRegId());
                if (regIdLong != null) {
                    User user = userById.get(regIdLong);
                    if (user != null) {
                        regName = user.getUserName();
                        regPositionName = user.getPositionCode() == null ? null : positionCodeToName.get(user.getPositionCode());
                        regDepartmentName = user.getDepartmentCode() == null ? null : departmentCodeToName.get(user.getDepartmentCode());
                    }
                }
            }
        }
        // Measure: nodeMeasureId로 조회한 trackingId, name
        NodeMeasure measure = entity.getNodeMeasureId() == null ? null : measureById.get(entity.getNodeMeasureId());
        String nodeMeasureTrackingId = measure == null ? null : measure.getTrackingId();
        String nodeMeasureName = measure == null ? null : measure.getName();

        return SystemLogListItemResponse.from(entity, lang, menuCodeToName, actionCodeToName,
                regName, regPositionName, regDepartmentName, nodeMeasureTrackingId, nodeMeasureName);
    }

    /** 문자열을 Long으로 파싱. 실패 시 null (regId가 숫자 문자열이 아닐 때 사용). */
    private static Long parseLongOrNull(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
