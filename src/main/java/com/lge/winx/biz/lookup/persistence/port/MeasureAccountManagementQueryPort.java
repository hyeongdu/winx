package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Account 관리 페이지용 조회 Port. */
public interface MeasureAccountManagementQueryPort {

    Page<MeasureAccount> findMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable);

    /** 동일 필터로 전체 목록 조회 (페이지네이션 없음, sortOrderParentChild·isActive ASC) */
    List<MeasureAccount> findMeasureAccountForManagementAll(MeasureAccountListFilter filter);

    /** 코드 목록으로 계정 목록 조회 (level2 부모 조회 등) */
    List<MeasureAccount> findMeasureAccountsByCodeIn(Collection<String> codes);
}
