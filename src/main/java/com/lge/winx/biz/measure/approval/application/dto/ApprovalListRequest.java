package com.lge.winx.biz.measure.approval.application.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 전체 승인 목록 조회 API 요청 DTO (필터만 포함).
 * <p>
 * 조회 대상 사업은 businessId 단일 필수. 페이징·정렬은 Controller에서 Pageable로 받아 별도 전달.
 * 요청취소(approval_status_code=02) 건은 서비스/포트 단에서 조회 대상에서 제외.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "승인 목록 조회 필터 (businessId 필수, 나머지 복수 선택 가능)")
public class ApprovalListRequest {

    @Schema(description = "비즈니스 ID (필수). context user가 속한 비즈니스만 허용", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;
    @Schema(description = "Measure ID 목록 (node_measure.id). 복수 선택 가능")
    private List<Long> measureIds;
    @Schema(description = "Measure Owner ID 목록. 복수 선택 가능")
    private List<Long> measureOwnerIds;
    @Schema(description = "승인자 ID 목록 (member_no). 목록 한 행에 화면에 표시되는 승인자(displayApprover) 기준으로만 필터. 복수 선택 가능")
    private List<Long> approverIds;
    @Schema(description = "요청구분코드 (00:레벨상향, 01:DROP, 02:권한이관). 복수 선택 가능")
    private List<String> approvalTypeCodes;
    @Schema(description = "승인상태 (00:요청, 01:승인, 03:재검토, 04:승인취소). 요청취소(02) 제외. 복수 선택 가능. 목록 API에서는 응답에 보이는 표시용 상태 기준으로 필터(순차 승인 시 본인 단계만 승인한 경우 01로 간주)")
    private List<String> approvalStatusCodes;
    @Schema(description = "레벨 코드 (measure_level.code, 예: 01=IL1). 복수 선택 가능")
    private List<String> measureLevelCodes;
    @Schema(description = "연도. measure startYear~endYear 구간에 포함되면 조회")
    private Integer year;
    @Schema(description = "키워드 검색. measureTrackingId/measureName/measureOwnerName(이름 부분 일치 사용자 ID) 중 하나라도 일치하면 조회")
    private String keyword;
    @Schema(description = "언어 (ko/en). com_code 명칭 치환에 사용")
    private String lang;
}
