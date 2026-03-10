package com.lge.winx.biz.lookup.application;

import com.lge.winx.biz.lookup.application.dto.MeasureAccountCreateCommand;
import com.lge.winx.biz.lookup.application.port.MeasureAccountCreateUseCase;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.MeasureAccountCommandPort;
import java.util.Set;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 측정 계정(Measure Account) 등록 서비스.
 *
 * <h3>sortOrder 등록 규칙</h3>
 * <ul>
 *   <li><b>level 1 (부모)</b>: level 1인 행들 내에서만 순서를 다룬다. 클라이언트가 준 sortOrder에 새 행을 넣고,
 *       level 1 중 그 순번 이상인 행(기타 KPI 포함)을 한 칸씩 뒤로 밀어 자리를 만든다. 기타 KPI는 level 1 중 맨 마지막이 되며, level 2 행은 영향받지 않는다.</li>
 *   <li><b>level 2 (자식)</b>: 같은 부모(parentCode) 안에서만 순서를 다룬다. 같은 부모 밑에서 sortOrder 이상인
 *       형제들만 한 칸씩 밀고, 기타 KPI(level 1)는 해당 집합에 없어 영향받지 않는다.</li>
 * </ul>
 *
 * <h3>예시 (level 1 등록)</h3>
 * <pre>
 *   등록 전: AC0001=1, AC0002=2, AC0000(기타)=3
 *   요청: sortOrder=2 로 새 부모 등록
 *   → sortOrder >= 2 인 행 전부 +1 → AC0002=3, AC0000=4
 *   → 새 행을 sortOrder=2 로 저장
 *   등록 후: AC0001=1, 새계정=2, AC0002=3, AC0000=4
 * </pre>
 *
 * <h3>예시 (level 2 등록)</h3>
 * <pre>
 *   부모 AC0001 밑 자식: AC0010=1, AC0011=2
 *   요청: parentCode=AC0001, sortOrder=2 로 새 자식 등록
 *   → parentCode=AC0001 이고 sortOrder >= 2 인 행만 +1 → AC0011=3
 *   → 새 행을 parentCode=AC0001, sortOrder=2 로 저장
 *   등록 후: AC0010=1, 새계정=2, AC0011=3 (기타 KPI는 level 1이라 변경 없음)
 * </pre>
 */
@Service
@RequiredArgsConstructor
public class MeasureAccountCreateService implements MeasureAccountCreateUseCase {

    private final MeasureAccountCommandPort measureAccountCommandPort;

    @Override
    @Transactional
    public String create(MeasureAccountCreateCommand command) {
        if (measureAccountCommandPort.existsByNameIgnoreCase(command.getName())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && measureAccountCommandPort.existsByNameEnIgnoreCase(command.getNameEn())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        // 시스템 예약 4개 계정(AC0001, AC0145, AC0146, AC0000)의 name/name_en과 겹치면 등록 불가
        Set<String> reservedNamesLower = measureAccountCommandPort.getSystemReservedNameAndNameEnLower(null);
        if (reservedNamesLower.contains(command.getName().trim().toLowerCase())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME);
        }
        if (command.getNameEn() != null && !command.getNameEn().isBlank()
                && reservedNamesLower.contains(command.getNameEn().trim().toLowerCase())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_DUPLICATE_NAME_EN);
        }
        if (command.getLevel() != null && command.getLevel() == 2 && (command.getParentCode() == null || command.getParentCode().isBlank())) {
            throw new CustomApiException(BaseErrorCode.LOOKUP_ACCOUNT_PARENT_REQUIRED);
        }
        int sortOrder = command.getSortOrder();
        String code = measureAccountCommandPort.generateNextCode();
        // 새 행이 들어갈 자리(sortOrder)를 만들기 위해, 그 순번 이상인 행들을 한 칸씩 뒤로 밀기
        if (command.getLevel() != null && command.getLevel() == 1) {
            // level 1: 전체(기타 KPI 포함)에서 요청한 sortOrder 이상인 행 전부 +1 → 기타 KPI도 맨 뒤로 유지
            measureAccountCommandPort.shiftSortOrderFromIncludingOtherKpi(sortOrder);
        } else {
            // level 2: 같은 부모(parentCode) 밑에서만 요청한 sortOrder 이상인 행 +1 → 기타 KPI(level 1)는 미포함
            measureAccountCommandPort.shiftSortOrderFromForParent(sortOrder, command.getParentCode());
        }
        String regId = ContextInfoUtil.getContextMemberNoToString();
        MeasureAccount entity = new MeasureAccount();
        entity.setCode(code);
        entity.setLevel(command.getLevel() != null ? command.getLevel() : 1);
        entity.setParentCode(command.getParentCode());
        entity.setName(command.getName());
        entity.setNameEn(command.getNameEn());
        entity.setSortOrder(sortOrder);
        entity.setIsTotal(command.getIsTotal() != null ? command.getIsTotal() : false);
        entity.setIsDisplay(command.getIsDisplay() != null ? command.getIsDisplay() : true);
        entity.setIsActive(command.getIsActive() != null ? command.getIsActive() : true);
        entity.setRegId(regId);
        entity.setRegDtm(AppClock.nowDateTime());
        measureAccountCommandPort.save(entity);
        return code;
    }
}
