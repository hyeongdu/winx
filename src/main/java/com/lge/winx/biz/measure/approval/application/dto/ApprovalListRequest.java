package com.lge.winx.biz.measure.approval.application.dto;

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
public class ApprovalListRequest {

    /** 비즈니스(사업) ID. 필수이며, context user가 해당 사업에 속한 경우만 허용 */
    private Long businessId;
    /** Measure ID 목록 (node_measure.id). 복수 선택 시 해당 메저들의 승인 건만 조회 */
    private List<Long> measureIds;
    /** Measure Owner 사용자 ID 목록. 복수 선택 시 해당 Owner의 메저 승인 건만 */
    private List<Long> measureOwnerIds;
    /** 승인자 ID 목록 (현재 차례 승인자 member_no). 복수 선택 시 해당 승인자에게 온 건만 */
    private List<Long> approverIds;
    /** 요청구분 코드 목록 (00:레벨상향, 01:DROP, 02:권한이관). 복수 선택 가능 */
    private List<String> approvalTypeCodes;
    /** 승인상태 코드 목록 (00:요청, 01:승인, 03:재검토, 04:승인취소). 02 요청취소는 조회 제외. 복수 선택 가능 */
    private List<String> approvalStatusCodes;
    /** Measure 레벨 코드 목록 (레벨상향 from/to 조건). 복수 선택 가능 */
    private List<String> measureLevelCodes;
    /** 연도 (선택). 해당 연도가 measure의 startYear~endYear 구간에 포함되면 해당 measure의 승인 건만 조회 */
    private Integer year;
}
