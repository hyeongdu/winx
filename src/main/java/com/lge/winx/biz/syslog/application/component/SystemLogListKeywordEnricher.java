package com.lge.winx.biz.syslog.application.component;

import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 시스템 로그 목록의 {@code keyword}를 승인 목록({@link com.lge.winx.biz.measure.approval.application.component.ApprovalListQueryFilterResolver})과
 * 동일한 방식으로 해석: 이름 부분 일치 사용자 ID를 조회해 Measure Owner·reg_id 매칭에 사용.
 * <p>목록 조회 JPQL에는 User 를 join 하지 않고, 이 컴포넌트에서 구한 ID만 리포지토리 IN 조건에 넘긴다.</p>
 */
@Component
@RequiredArgsConstructor
public class SystemLogListKeywordEnricher {

    private final UserQueryPort userQueryPort;

    public void enrich(SystemLogListFilter filter) {
        if (filter == null) {
            return;
        }
        String raw = filter.getKeyword();
        if (raw == null || raw.isBlank()) {
            filter.setKeyword(null);
            filter.setKeywordOwnerIds(null);
            return;
        }
        String kw = raw.trim();
        filter.setKeyword(kw);
        filter.setKeywordOwnerIds(userQueryPort.findIdsByNameContaining(kw));
    }
}
