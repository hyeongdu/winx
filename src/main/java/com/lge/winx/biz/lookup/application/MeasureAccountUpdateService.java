package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountUpdateCommand;
import com.lge.winx.biz.lookup.domain.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.application.port.MeasureAccountUpdateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountCommandPort;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 측정 계정(Measure Account) 수정 서비스.
 *
 * <h3>sortOrder 수정 규칙</h3>
 * <ul>
 *   <li><b>level 1 (부모)</b>: level 1인 행들 내에서만 순서를 다룬다. 클라이언트가 준 sortOrder를 그대로 사용하고,
 *       level 1 중 해당 순번·그 뒤 순번을 한 칸씩 뒤로 밀며 수정 대상만 새 순번에 둔다. 수정 후 기타 KPI(AC0000)는
 *       level 1 중 맨 뒤(마지막 순번 n)로 보낸다. 수정 후 level 1 전체를 1..n으로 재부여하여 기타 KPI=n이 되게 한다. level 2 행은 영향받지 않는다.</li>
 *   <li><b>level 2 (자식)</b>: 같은 부모(parentCode) 안에서만 순서를 다룬다. 클라이언트 sortOrder 기준으로
 *       같은 부모 밑 형제들만 한 칸씩 밀고, 수정 후 해당 부모 밑 자식들을 1..n으로 재부여하여 순차 유지. 기타 KPI(level 1)는 영향 없음.</li>
 * </ul>
 *
 * <h3>예시 (level 1)</h3>
 *
 * <p><b>예1) 앞으로 이동 (3번 → 2번)</b>
 * <pre>
 *   수정 전: AC0001=1, AC0002=2, AC0003=3, AC0004=4, AC0000(기타)=5
 *   요청: AC0003의 sortOrder=2
 *   → level 1 중 sortOrder>=2, AC0003 제외 +1 → AC0002:3, AC0004:5, AC0000:6 → AC0003:2
 *   → 1..n 재부여 후: AC0001=1, AC0003=2, AC0002=3, AC0004=4, AC0000=5
 * </pre>
 *
 * <p><b>예2) 뒤로 이동 (2번 → 4번)</b>
 * <pre>
 *   수정 전: AC0001=1, AC0002=2, AC0003=3, AC0004=4, AC0000(기타)=5
 *   요청: AC0002의 sortOrder=4
 *   → level 1 중 sortOrder>=4, AC0002 제외 +1 → AC0004:5, AC0000:6 → AC0002:4
 *   → 1..n 재부여 후: AC0001=1, AC0003=2, AC0004=3, AC0002=4, AC0000=5
 * </pre>
 *
 * <p><b>예3) 맨 앞으로 (4번 → 1번)</b>
 * <pre>
 *   수정 전: AC0001=1, AC0002=2, AC0003=3, AC0004=4, AC0000(기타)=5
 *   요청: AC0004의 sortOrder=1
 *   → level 1 중 sortOrder>=1, AC0004 제외 +1 → AC0001:2, AC0002:3, AC0003:4, AC0000:6 → AC0004:1
 *   → 1..n 재부여 후: AC0004=1, AC0001=2, AC0002=3, AC0003=4, AC0000=5
 * </pre>
 *
 * <p><b>예4) 맨 뒤로 (1번 → 5번, 기타 직전)</b>
 * <pre>
 *   수정 전: AC0001=1, AC0002=2, AC0003=3, AC0004=4, AC0000(기타)=5
 *   요청: AC0001의 sortOrder=5
 *   → level 1 중 sortOrder>=5, AC0001 제외 +1 → AC0000:6 → AC0001:5
 *   → 1..n 재부여 후: AC0002=1, AC0003=2, AC0004=3, AC0001=4, AC0000=5
 * </pre>
 *
 * <h3>예시 (level 2)</h3>
 *
 * <p><b>예1) 맨 앞으로 (3번 → 1번)</b>
 * <pre>
 *   부모 AC0001 밑: AC0010=1, AC0011=2, AC0012=3
 *   요청: AC0012의 sortOrder=1
 *   → 같은 부모 안 sortOrder>=1, AC0012 제외 +1 → AC0010:2, AC0011:3 → AC0012:1
 *   → 1..n 재부여 후: AC0012=1, AC0010=2, AC0011=3
 * </pre>
 *
 * <p><b>예2) 뒤로 이동 (1번 → 3번)</b>
 * <pre>
 *   부모 AC0001 밑: AC0010=1, AC0011=2, AC0012=3
 *   요청: AC0010의 sortOrder=3
 *   → 같은 부모 안 sortOrder>=3, AC0010 제외 +1 → AC0012:4 → AC0010:3
 *   → 1..n 재부여 후: AC0011=1, AC0010=2, AC0012=3
 * </pre>
 *
 * <p><b>예3) 맨 뒤로 (1번 → 3번)</b> — 자식 3개일 때 sortOrder=3이 맨 뒤
 * <pre>
 *   부모 AC0001 밑: AC0010=1, AC0011=2, AC0012=3
 *   요청: AC0010의 sortOrder=3 → 예2와 동일 처리
 *   → 1..n 재부여 후: AC0011=1, AC0010=2, AC0012=3
 * </pre>
 *
 * <p><b>예4) 순서 변경 없음</b> — 요청 sortOrder가 현재와 같으면 shift 없이 그대로, 재부여만 수행
 * <pre>
 *   부모 AC0001 밑: AC0010=1, AC0011=2
 *   요청: AC0010의 sortOrder=1 (현재와 동일)
 *   → shift 호출 안 함, 저장 후 같은 부모 밑 1..n 재부여 → AC0010=1, AC0011=2
 * </pre>
 */
@Service
@RequiredArgsConstructor
public class MeasureAccountUpdateService implements MeasureAccountUpdateUseCase {

    private final MeasureAccountCommandPort measureAccountCommandPort;

    @Override
    @Transactional
    public String update(String code, MeasureAccountUpdateCommand command) {
        if (measureAccountCommandPort.existsByNameIgnoreCaseAndCodeNot(command.getName(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && measureAccountCommandPort.existsByNameEnIgnoreCaseAndCodeNot(command.getNameEn(), code)) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        MeasureAccount entity = measureAccountCommandPort.findByCode(code)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.LOOKUP_NOT_FOUND));
        // 시스템 예약 4개 계정(AC0001, AC0145, AC0146, AC0000)의 name/name_en과 겹치면 수정 불가 (수정 대상 자신 제외)
        Set<String> reservedNamesLower = measureAccountCommandPort.getSystemReservedNameAndNameEnLower(code);
        if (reservedNamesLower.contains(command.getName().trim().toLowerCase())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && reservedNamesLower.contains(command.getNameEn().trim().toLowerCase())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        boolean isOtherKpiParent = MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode().equals(code);
        boolean isOtherKpiChild = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode().equals(code);
        boolean isNotApplicableOrChild = MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode().equals(code)
                || MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode().equals(entity.getParentCode());
        boolean sortLocked = isOtherKpiParent || isOtherKpiChild || isNotApplicableOrChild;
        entity.setName(command.getName());
        entity.setNameEn(command.getNameEn());
        entity.setIsActive(command.getIsActive());
        if (!sortLocked) {
            // 클라이언트가 요청한 sortOrder를 보정 없이 그대로 사용 (기타 KPI보다 뒤로 두라는 제한 없음)
            int newSort = command.getSortOrder();
            if (entity.getSortOrder() != null && !entity.getSortOrder().equals(newSort)) {
                // 새 순번 자리를 만들기 위해: 해당 순번 및 그 뒤에 있는 행들을 한 칸씩 뒤로 밀기 (이동 대상 행은 제외)
                if (entity.getLevel() != null && entity.getLevel() == 1) {
                    // level 1: 전체 행(기타 KPI 포함) 중 sortOrder >= newSort 인 행만 +1, 현재 수정 중인 code 제외
                    measureAccountCommandPort.shiftSortOrderFromIncludingOtherKpiExcept(newSort, code);
                } else if (entity.getParentCode() != null && !entity.getParentCode().isBlank()) {
                    // level 2: 같은 parentCode를 가진 행들만 대상. 기타 KPI(level 1)는 parentCode가 없어 영향 없음
                    measureAccountCommandPort.shiftSortOrderFromForParentExcept(newSort, entity.getParentCode(), code);
                }
            }
            entity.setSortOrder(newSort);
        }
        entity.setUpdId(ContextInfoUtil.getContextMemberNoToString());
        entity.setUpdDtm(AppClock.nowDateTime());
        measureAccountCommandPort.save(entity);
        boolean isNotApplicableParent = MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode().equals(code);
        if (entity.getLevel() != null && entity.getLevel() == 1 && !isOtherKpiParent && !isNotApplicableParent) {
            ensureOtherKpiLast();
        } else if (entity.getLevel() != null && entity.getLevel() == 2 && entity.getParentCode() != null && !entity.getParentCode().isBlank()) {
            renumberSiblings(entity.getParentCode());
        }
        return code;
    }

    /**
     * level 1 행들을 현재 순서대로 1..n 재부여. Not Applicable(AC0001)은 항상 1번, 기타 KPI(AC0000)는 항상 맨 뒤(n번).
     */
    private void ensureOtherKpiLast() {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        var now = AppClock.nowDateTime();
        var level1List = measureAccountCommandPort.findLevel1OrderBySortOrderAscOtherKpiLast();
        for (int i = 0; i < level1List.size(); i++) {
            MeasureAccount e = level1List.get(i);
            e.setSortOrder(i + 1);
            e.setUpdId(updId);
            e.setUpdDtm(now);
            measureAccountCommandPort.save(e);
        }
    }

    /**
     * 같은 부모(parentCode) 밑 자식들을 현재 순서대로 1..n 재부여.
     */
    private void renumberSiblings(String parentCode) {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        var now = AppClock.nowDateTime();
        var children = measureAccountCommandPort.findChildrenByParentCodeOrderBySortOrderAsc(parentCode);
        for (int i = 0; i < children.size(); i++) {
            MeasureAccount e = children.get(i);
            e.setSortOrder(i + 1);
            e.setUpdId(updId);
            e.setUpdDtm(now);
            measureAccountCommandPort.save(e);
        }
    }
}
