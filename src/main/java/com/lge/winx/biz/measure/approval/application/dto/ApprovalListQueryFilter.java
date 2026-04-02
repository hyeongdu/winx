package com.lge.winx.biz.measure.approval.application.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 승인 목록 조회 필터 (Application → Port/Repository 전달용).
 * <p>
 * 서비스에서 권한 분기 후 설정한 restrictToMyMeasures, contextUserId와 요청의 필터 목록을 담는다.
 * 요청취소(02) 제외 및 승인취소(04)는 타인 건만 제외(본인이 승인취소한 건은 포함)는 Repository JPQL에서 처리.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ApprovalListQueryFilter {

    /** 조회 대상 사업 ID. null이면 사업 조건 미적용 */
    private Long businessId;
    /** true: contextUserId가 measure_owner_id / module_leader_id / module_controller_id 중 하나인 Measure의 승인 건만 조회 (일반 사용자). false: 해당 사업 전체 (PMO/Admin) */
    private boolean restrictToMyMeasures;
    /** true: 조회자가 해당 비즈니스(businessId)의 PMO 또는 Admin. 이 경우 표시용 승인상태는 measure_approver 전체가 모두 승인(01)일 때만 "승인", 하나라도 요청(00)이면 "요청". */
    private boolean viewerIsPmoOrAdmin;
    /** 로그인 사용자 ID (member_no). restrictToMyMeasures=true일 때 본인 Measure 조건에 사용 */
    private Long contextUserId;
    /** Measure ID 목록 필터 (node_measure.id) */
    private List<Long> measureIds;
    /** Measure Owner 사용자 ID 목록 필터 */
    private List<Long> measureOwnerIds;
    /** 현재 차례 승인자 ID 목록 필터 (measure_approver.approver_id, status=요청) */
    private List<Long> approverIds;
    /** 요청구분 코드 목록 (00:레벨상향, 01:DROP, 02:권한이관) */
    private List<String> approvalTypeCodes;
    /** 승인상태 코드 목록 (02 요청취소는 Repository에서 제외; 04는 본인 승인취소 건만 조건부 포함) */
    private List<String> approvalStatusCodes;
    /** Measure 레벨 코드 목록 (레벨상향 from/to) */
    private List<String> measureLevelCodes;
    /** 연도. measure의 [startYear, endYear]에 포함되면 해당 measure 포함 */
    private Integer year;
    /** 키워드 검색. measureTrackingId/measureName/Owner 이름(→ID) OR 조건 */
    private String keyword;
    /** owner name 키워드 전처리 결과 사용자 ID 목록. 비어있으면 owner OR 조건을 추가하지 않음 */
    private List<Long> keywordOwnerIds;
}
