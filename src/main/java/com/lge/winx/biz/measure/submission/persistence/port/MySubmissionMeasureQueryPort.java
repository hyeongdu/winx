package com.lge.winx.biz.measure.submission.persistence.port;

import com.lge.winx.biz.measure.submission.persistence.dto.MySubmissionMeasureDto;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MySubmissionMeasureQueryPort {

    /**
     * 주어진 Measure ID 리스트를 대상으로 제출 이력이 있는 Measure ID Set 반환
     */
    Set<Long> findSubmittedMeasureIds(List<Long> measureIds);

    /**
     * 특정 Owner의 Measure 목록 — LEFT JOIN MeasureSubmission(year/month).
     * sort: "field,direction" 형식 (예: "isSubmitted,asc"). 기본: "isSubmitted,asc"
     */
    Page<MySubmissionMeasureDto> findPageByOwnerAndBusinessOrderBySubmission(
            Long ownerId, Long businessId, String statusCode, List<String> levelCodes,
            String search, int year, int month, Integer yearFilter, String sort, Pageable pageable);

    /**
     * PMO/ADMIN — Business 전체 Measure 목록 — LEFT JOIN MeasureSubmission(year/month).
     * sort: "field,direction" 형식 (예: "isSubmitted,asc"). 기본: "isSubmitted,asc"
     */
    Page<MySubmissionMeasureDto> findPageByBusinessOrderBySubmission(
            Long businessId, String statusCode, List<String> levelCodes,
            String search, int year, int month, Integer yearFilter, String sort, Pageable pageable);

    /**
     * 기본 정렬(regDtm DESC) 기준으로 특정 Measure가 위치한 페이지 번호(0-based) 반환.
     * measureId, trackingId 중 하나를 지정. measureId 우선.
     * ownerId null → PMO/ADMIN(business 전체), non-null → 해당 owner 필터.
     * 해당 Measure가 결과셋에 없으면 0 반환.
     */
    int findDefaultSortPageOf(Long measureId, String trackingId, Long ownerId, Long businessId,
            String statusCode, List<String> levelCodes, String search, int year, int month, Integer yearFilter, int pageSize);
}
