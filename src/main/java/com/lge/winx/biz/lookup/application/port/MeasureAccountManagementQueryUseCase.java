package com.lge.winx.biz.lookup.application.port;

import com.lge.winx.biz.lookup.api.dto.management.MeasureAccountManagementResponse;
import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Account 관리 페이지용 조회 UseCase. */
public interface MeasureAccountManagementQueryUseCase {

    Page<MeasureAccountManagementResponse> getMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable);

    /** 동일 필터로 전체 목록 조회 (페이지네이션 없음) */
    List<MeasureAccountManagementResponse> getMeasureAccountForManagementAll(MeasureAccountListFilter filter);
}
