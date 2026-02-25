package com.lge.winx.biz.syslog.api.dto;

import com.lge.winx.biz.syslog.persistence.entity.SystemLog;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 시스템 로그 목록 한 행 API 응답 DTO.
 * <ul>
 *   <li>logDetail: lang에 따라 log_detail 또는 log_detail_en 중 하나만 노출.</li>
 *   <li>메뉴/액션 명: com_code의 name/name_en (lang 기준).</li>
 *   <li>등록자: regId, regName, regPositionName, regDepartmentName (application에서 user·com_code 조회 후 채움, regId=SYSTEM이면 regName="시스템").</li>
 *   <li>Measure: nodeMeasureId, nodeMeasureTrackingId, nodeMeasureName (application에서 node_measure 조회 후 채움).</li>
 * </ul>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "시스템 로그 목록 한 행 (일시, 사용자, Measure ID/명, 메뉴, 액션 타입, 상세 내용, IP)")
public class SystemLogListItemResponse {

    @Schema(description = "로그 ID", example = "1")
    private Long id;
    @Schema(description = "등록 일시")
    private LocalDateTime regDtm;
    @Schema(description = "등록자 ID")
    private String regId;
    @Schema(description = "등록자 이름 (regId가 SYSTEM이면 '시스템')")
    private String regName;
    @Schema(description = "등록자 직급 명 (com_code)")
    private String regPositionName;
    @Schema(description = "등록자 부서 명 (com_code)")
    private String regDepartmentName;
    @Schema(description = "Measure ID (node_measure.id)", example = "100")
    private Long nodeMeasureId;
    @Schema(description = "Measure Tracking ID (node_measure.tracking_id)")
    private String nodeMeasureTrackingId;
    @Schema(description = "Measure Name (node_measure.name)")
    private String nodeMeasureName;
    @Schema(description = "Business ID (node_business.id)", example = "1")
    private Long nodeBusinessId;
    @Schema(description = "메뉴 타입 코드 (system_log_menu_type_code)")
    private String systemLogMenuTypeCode;
    @Schema(description = "메뉴 타입 명 (com_code name/name_en, lang 기준)")
    private String systemLogMenuTypeName;
    @Schema(description = "액션 타입 코드 (system_log_action_type_code)")
    private String systemLogActionTypeCode;
    @Schema(description = "액션 타입 명 (com_code name/name_en, lang 기준)")
    private String systemLogActionTypeName;
    @Schema(description = "상세 내용 (lang에 따라 log_detail 또는 log_detail_en)")
    private String logDetail;
    @Schema(description = "IP 주소")
    private String ip;

    /** regId가 "SYSTEM"일 때 표시할 이름 (application 계층에서 사용) */
    public static final String SYSTEM_REG_NAME = "시스템";

    /**
     * 엔티티 + application에서 조회한 보강 데이터로 응답 DTO 생성.
     *
     * @param entity 로그 엔티티
     * @param lang ko/en (logDetail·메뉴/액션 명 다국어 선택)
     * @param menuCodeToName 메뉴 타입 코드 → 표시명
     * @param actionCodeToName 액션 타입 코드 → 표시명
     * @param regName 등록자 이름 (regId=SYSTEM이면 "시스템")
     * @param regPositionName 등록자 직급 명 (com_code)
     * @param regDepartmentName 등록자 부서 명 (com_code)
     * @param nodeMeasureTrackingId Measure tracking_id (node_measure 조회 결과)
     * @param nodeMeasureName Measure name (node_measure 조회 결과)
     */
    public static SystemLogListItemResponse from(
            SystemLog entity,
            String lang,
            Map<String, String> menuCodeToName,
            Map<String, String> actionCodeToName,
            String regName,
            String regPositionName,
            String regDepartmentName,
            String nodeMeasureTrackingId,
            String nodeMeasureName) {
        if (entity == null) {
            return null;
        }
        // lang이 en이면 log_detail_en 우선, 아니면 log_detail 우선 (없으면 반대쪽 사용)
        boolean useEn = lang != null && lang.trim().toLowerCase().startsWith("en");
        String logDetailText = useEn
                ? (entity.getLogDetailEn() != null && !entity.getLogDetailEn().isBlank() ? entity.getLogDetailEn() : entity.getLogDetail())
                : (entity.getLogDetail() != null && !entity.getLogDetail().isBlank() ? entity.getLogDetail() : entity.getLogDetailEn());
        String menuName = entity.getSystemLogMenuTypeCode() == null ? null : menuCodeToName.get(entity.getSystemLogMenuTypeCode());
        String actionName = entity.getSystemLogActionTypeCode() == null ? null : actionCodeToName.get(entity.getSystemLogActionTypeCode());
        return SystemLogListItemResponse.builder()
                .id(entity.getId())
                .regDtm(entity.getRegDtm())
                .regId(entity.getRegId())
                .regName(regName)
                .regPositionName(regPositionName)
                .regDepartmentName(regDepartmentName)
                .nodeMeasureId(entity.getNodeMeasureId())
                .nodeMeasureTrackingId(nodeMeasureTrackingId)
                .nodeMeasureName(nodeMeasureName)
                .nodeBusinessId(entity.getNodeBusinessId())
                .systemLogMenuTypeCode(entity.getSystemLogMenuTypeCode())
                .systemLogMenuTypeName(menuName)
                .systemLogActionTypeCode(entity.getSystemLogActionTypeCode())
                .systemLogActionTypeName(actionName)
                .logDetail(logDetailText)
                .ip(entity.getIp())
                .build();
    }
}
