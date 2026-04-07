package com.lge.winx.biz.syslog.api;

import com.lge.winx.biz.syslog.api.dto.SystemLogListItemResponse;
import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import com.lge.winx.biz.syslog.application.port.SystemLogExportUseCase;
import com.lge.winx.biz.syslog.application.port.SystemLogQueryUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 시스템 로그 조회 API.
 * <ul>
 *   <li>필수: nodeBusinessId.</li>
 *   <li>선택 필터: userId, measureTrackingId, measureName, keyword(통합 검색: Measure·등록자 이름·부서 — Measure Owner는 키워드 제외), systemLogMenuTypeCode, systemLogActionTypeCode, regDtmStart, regDtmEnd (null이면 미적용).</li>
 *   <li>페이지네이션: page, size, sort (기본 reg_dtm 내림차순). sort 허용: regDtm, measureTrackingId/nodeMeasureTrackingId, measureName/nodeMeasureName, logDetail(lang 반영), ip, 메뉴·액션(systemLogMenuTypeCode/menuTypeCode/systemLogMenuTypeName/menuTypeName 등 — com_code left join 후 표시명 기준, 동일 코드 2차 정렬).</li>
 * </ul>
 */
@RestController
@RequestMapping("/v2/systemlog")
@RequiredArgsConstructor
@Tag(name = "V2 System Log Query", description = "시스템 로그 조회 API (필터, 페이지네이션)")
public class SystemLogQueryController {

    private final SystemLogQueryUseCase systemLogQueryUseCase;
    private final SystemLogExportUseCase systemLogExportUseCase;

    @Operation(summary = "시스템 로그 목록 조회", description = "nodeBusinessId 필수. lang으로 다국어(log_detail/메뉴·액션 명) 선택. keyword는 Measure 이름·trackingId 부분 일치 및 사용자 이름·부서명(한/영) 부분 일치 시 등록자(reg_id)만 매칭(Measure Owner 제외). userId/measureTrackingId/measureName 등과 AND 조합.")
    @GetMapping
    public BaseResDto<Page<SystemLogListItemResponse>> getSystemLogs(
            @Parameter(description = "Business ID", required = true)
            @RequestParam Long nodeBusinessId,
            @Parameter(description = "언어 (ko/en)", example = "ko")
            @RequestParam(required = false, defaultValue = "ko") String lang,
            @Parameter(description = "사용자 ID (reg_id)")
            @RequestParam(required = false) String userId,
            @Parameter(description = "Measure Tracking ID (부분 일치)")
            @RequestParam(required = false) String measureTrackingId,
            @Parameter(description = "Measure Name (부분 일치)")
            @RequestParam(required = false) String measureName,
            @Parameter(description = "통합 검색: Measure 이름·trackingId LIKE, 사용자 이름·부서명(한/영) LIKE 시 등록자(reg_id)만 매칭")
            @RequestParam(required = false) String keyword,
            @Parameter(description = "메뉴 타입 코드 (system_log_menu_type_code)")
            @RequestParam(required = false) String systemLogMenuTypeCode,
            @Parameter(description = "액션 타입 코드 (system_log_action_type_code)")
            @RequestParam(required = false) String systemLogActionTypeCode,
            @Parameter(description = "시작일 (reg_dtm 이상)", example = "2025-01-01")
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate regDtmStart,
            @Parameter(description = "종료일 (reg_dtm 이하)", example = "2025-01-31")
            @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate regDtmEnd,
            @ParameterObject @PageableDefault(size = 20, sort = "regDtm", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        // 쿼리 파라미터 → 조회 필터. 미전달 시 null → 해당 조건 미적용. 날짜는 당일 00:00 / 23:59:59 로 변환
        SystemLogListFilter filter = SystemLogListFilter.builder()
                .nodeBusinessId(nodeBusinessId)
                .userId(userId)
                .measureTrackingId(measureTrackingId)
                .measureName(measureName)
                .keyword(keyword)
                .systemLogMenuTypeCode(systemLogMenuTypeCode)
                .systemLogActionTypeCode(systemLogActionTypeCode)
                .regDtmStart(regDtmStart == null ? null : LocalDateTime.of(regDtmStart, LocalTime.MIN))
                .regDtmEnd(regDtmEnd == null ? null : LocalDateTime.of(regDtmEnd, LocalTime.MAX))
                .build();
        Page<SystemLogListItemResponse> response = systemLogQueryUseCase.getSystemLogs(filter, pageable, lang);
        return BaseResDto.success(response);
    }

    @Operation(summary = "시스템 로그 내보내기용 목록 (JSON)", description = "목록과 동일한 필터 적용, 페이지네이션 없이 전체 조회. 프론트에서 수신 후 엑셀 등 가공.")
    @GetMapping("/excel")
    public BaseResDto<List<SystemLogListItemResponse>> getSystemLogsForExport(
            @Parameter(description = "Business ID", required = true) @RequestParam Long nodeBusinessId,
            @Parameter(description = "언어 (ko/en)") @RequestParam(required = false, defaultValue = "ko") String lang,
            @Parameter(description = "사용자 ID (reg_id)") @RequestParam(required = false) String userId,
            @Parameter(description = "Measure Tracking ID (부분 일치)") @RequestParam(required = false) String measureTrackingId,
            @Parameter(description = "Measure Name (부분 일치)") @RequestParam(required = false) String measureName,
            @Parameter(description = "통합 검색 (목록과 동일)") @RequestParam(required = false) String keyword,
            @Parameter(description = "메뉴 타입 코드") @RequestParam(required = false) String systemLogMenuTypeCode,
            @Parameter(description = "액션 타입 코드") @RequestParam(required = false) String systemLogActionTypeCode,
            @Parameter(description = "시작일 (reg_dtm 이상)", example = "2025-01-01") @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate regDtmStart,
            @Parameter(description = "종료일 (reg_dtm 이하)", example = "2025-01-31") @RequestParam(required = false) @DateTimeFormat(iso = ISO.DATE) LocalDate regDtmEnd
    ) {
        SystemLogListFilter filter = SystemLogListFilter.builder()
                .nodeBusinessId(nodeBusinessId)
                .userId(userId)
                .measureTrackingId(measureTrackingId)
                .measureName(measureName)
                .keyword(keyword)
                .systemLogMenuTypeCode(systemLogMenuTypeCode)
                .systemLogActionTypeCode(systemLogActionTypeCode)
                .regDtmStart(regDtmStart == null ? null : LocalDateTime.of(regDtmStart, LocalTime.MIN))
                .regDtmEnd(regDtmEnd == null ? null : LocalDateTime.of(regDtmEnd, LocalTime.MAX))
                .build();
        List<SystemLogListItemResponse> list = systemLogExportUseCase.getSystemLogsForExport(filter, lang);
        return BaseResDto.success(list);
    }
}
