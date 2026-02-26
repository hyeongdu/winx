package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalListQueryFilter;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRawItem;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * 전체 승인 목록 조회 Port (Persistence Adapter 의존성 역전용).
 * <p>
 * 필터·페이징 조건에 맞는 승인 건을 원시 데이터(RawItem) 페이지로 반환.
 * 한글명·사용자 이름 등 보강은 Application 계층에서 수행.
 * 요청취소(approval_status_code=02) 건은 Repository 쿼리에서 제외된다.
 * </p>
 */
public interface MeasureApprovalListQueryPort {

    /**
     * 승인 목록 조회. 필터에 따라 비즈니스·본인 Measure 제한, 상태/타입/메저 등 조건 적용.
     *
     * @param pageable 페이징·정렬 (지원 속성: requestDate)
     * @param filter   비즈니스 ID, restrictToMyMeasures, context 사용자 ID, 기타 필터
     * @return 승인 목록 원시 행(RawItem) 페이지 (요청취소 제외)
     */
    Page<ApprovalListRawItem> findAll(Pageable pageable, ApprovalListQueryFilter filter);

    /**
     * 승인 목록 전체 조회 (페이징 없음). 엑셀 등 내보내기용. 정렬: requestDate 내림차순.
     *
     * @param filter 비즈니스 ID, restrictToMyMeasures, context 사용자 ID, 기타 필터
     * @return 승인 목록 원시 행(RawItem) 목록 (요청취소 제외)
     */
    List<ApprovalListRawItem> findAllForExport(ApprovalListQueryFilter filter);
}
