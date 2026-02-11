package com.lge.winx.biz.lookup.persistence.port;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountListFilter;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lookup Measure Account 관리 페이지용 조회 Port. (포트당 메서드 1개) */
public interface MeasureAccountManagementQueryPort {

    Page<MeasureAccount> findMeasureAccountForManagement(MeasureAccountListFilter filter, Pageable pageable);
}
