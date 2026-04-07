package com.lge.winx.biz.syslog.application.component;

import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.biz.syslog.application.dto.SystemLogListFilter;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 시스템 로그 목록의 {@code keyword}를 승인 목록({@link com.lge.winx.biz.measure.approval.application.component.ApprovalListQueryFilterResolver})과
 * 동일한 방식으로 해석하되, 부서명(department.name / name_en) 부분 일치 사용자도 포함해 ID를 조회해 등록자(reg_id) 매칭에만 사용(Measure Owner는 제외).
 * <p>목록 조회 JPQL에는 User 를 join 하지 않고, 이 컴포넌트에서 구한 ID만 리포지토리 reg_id IN 조건에 넘긴다.</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SystemLogListKeywordEnricher {

    private final UserQueryPort userQueryPort;

    public void enrich(SystemLogListFilter filter) {
        if (filter == null) {
            log.debug("[SystemLogListKeyword] enrich skipped: filter is null");
            return;
        }
        String raw = filter.getKeyword();
        if (raw == null || raw.isBlank()) {
            filter.setKeyword(null);
            filter.setKeywordOwnerIds(null);
            log.debug("[SystemLogListKeyword] enrich skipped: keyword blank, nodeBusinessId={}", filter.getNodeBusinessId());
            return;
        }
        String kw = raw.trim();
        filter.setKeyword(kw);
        List<Long> ownerIds = userQueryPort.findIdsByNameOrDepartmentContaining(kw);
        filter.setKeywordOwnerIds(ownerIds);
        log.info(
                "[SystemLogListKeyword] keyword='{}' nodeBusinessId={} matchedUserCount={}",
                kw,
                filter.getNodeBusinessId(),
                ownerIds.size());
        log.debug("[SystemLogListKeyword] matchedUserIds={}", ownerIds);
    }
}
