package com.lge.winx.biz.measure.shared.persistence.dto;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Measure 소유자 이관 목록 조회 필터 (Persistence 계층).
 * 노드 필터는 application에서 initiativeIds로 해결한 뒤 전달.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OwnerTransferListFilter {
    private Long nodeBusinessId;
    private String keyword;
    /** 노드로 필터링한 Initiative ID 목록. null이면 initiative 조건 없음, empty면 매칭 없음. */
    private List<Long> initiativeIds;
    /** keyword로 owner name 검색 시 일치하는 사용자 ID 목록. null이면 owner name 조건 없음. */
    private List<Long> keywordOwnerIds;
    private boolean restrictToContextUser;
    private Long contextUserId;
}
