package com.lge.winx.biz.measure.nodemeasure.application.component;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;

import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;

import lombok.RequiredArgsConstructor;

/**
 * Measure OH 헤더({@link #validateMeasureOhAccountCode})와 Potential/실행({@link #validate})을 구분한다.
 * <p>OH Measure의 {@code measureAccountCode}는 Not Applicable(AC0001/AC0007) 허용(활성 lookup에 있으면 됨, level 무관).
 * Potential Plan·실행 Potential 쪽 코드에는 Not Applicable·기타(KPIs) 부모 등 금지 목록을 적용한다.
 * 일반 중계정은 lookup 상 {@code level = 2}만 허용. AC0052(기타 KPI 자식)는 행 단위 이름을 쓰므로 레벨 검증 생략.
 * IL1 임시저장 Potential Plan: 일반 중계정은 동일 코드 중복 불가, AC0052(기타 KPI 자식)는 동일 코드·이름 조합 중복 불가(이름은 trim 후 비교, 빈 이름끼리도 중복).
 * 실행 Potential 저장: {@link #validate}는 코드 목록만 검사한다. 동일 연도에 같은 계정(일반은 코드만, AC0052는 코드+이름)이 두 줄 오면 안 되며
 * {@link #assertNoDuplicatePotentialExecutionRowsPerYear(List)}로 검사한다(연도가 다르면 같은 코드 여러 줄 허용).</p>
 */
@Component
@RequiredArgsConstructor
public class MeasureIntermediateAccountValidator {

    private static final int INTERMEDIATE_LEVEL = 2;

    private static final String OTHERS_KPIS_CHILD_CODE =
            MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();

    private static final String NOT_APPLICABLE_CODE =
            MeasureAccountExcludedFromManagement.NOT_APPLICABLE.getCode();
    private static final String NOT_APPLICABLE_CHILD_CODE =
            MeasureAccountExcludedFromManagement.NOT_APPLICABLE_CHILD.getCode();

    /**
     * Potential Plan·실행 Potential에 쓰면 안 되는 코드. (OH Measure 헤더는 {@link #validateMeasureOhAccountCode}에서 별도 처리)
     */
    private static final Set<String> FORBIDDEN_FOR_POTENTIAL = Set.of(
            NOT_APPLICABLE_CODE,
            NOT_APPLICABLE_CHILD_CODE,
            MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode());

    private final LookUpCodeQueryPort lookUpCodeQueryPort;

    /**
     * OH Measure 헤더 {@code measureAccountCode}: Not Applicable 부모·자식(AC0001/AC0007) 허용(활성 lookup 존재만 확인).
     * 기타(KPIs) 부모(AC0000)는 OH 헤더에도 사용하지 않음. 그 외는 중계정(level 2)만 허용.
     */
    public void validateMeasureOhAccountCode(Long nodeBusinessId, String measureAccountCode) {
        if (!StringUtils.hasText(measureAccountCode)) {
            return;
        }
        String code = measureAccountCode.trim();
        if (MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode().equals(code)) {
            throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                    "measureAccountCode: " + code);
        }
        if (NOT_APPLICABLE_CODE.equals(code) || NOT_APPLICABLE_CHILD_CODE.equals(code)) {
            assertPresentInActiveLookup(nodeBusinessId, code);
            return;
        }
        if (OTHERS_KPIS_CHILD_CODE.equals(code)) {
            return;
        }
        assertEachIsActiveIntermediate(nodeBusinessId, Set.of(code));
    }

    /**
     * Potential Plan·실행 Potential용: 금지 코드·중계정(level 2) 검증. 실행 요청은 연도별 동일 코드 여러 줄 가능
     * (연도+계정 중복은 {@link #assertNoDuplicatePotentialExecutionRowsPerYear}).
     *
     * @param nodeBusinessId 노드 사업 ID (lookup Fallback에 사용, null 허용)
     * @param accountCodes Potential/실행 쪽 계정 코드만 (Measure 헤더 제외)
     */
    public void validate(Long nodeBusinessId, Iterable<String> accountCodes) {
        if (accountCodes == null) {
            return;
        }
        Set<String> toCheckLevel = new HashSet<>();
        for (String raw : accountCodes) {
            if (!StringUtils.hasText(raw)) {
                continue;
            }
            String code = raw.trim();
            if (FORBIDDEN_FOR_POTENTIAL.contains(code)) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                        "measureAccountCode: " + code);
            }
            if (OTHERS_KPIS_CHILD_CODE.equals(code)) {
                continue;
            }
            toCheckLevel.add(code);
        }
        if (toCheckLevel.isEmpty()) {
            return;
        }
        assertEachIsActiveIntermediate(nodeBusinessId, toCheckLevel);
    }

    /**
     * IL1 임시저장 Potential Plan 행만 대상.
     * <ul>
     *   <li>AC0052(기타 KPI 자식)가 아니면: 동일 계정 코드가 두 줄 이상이면 안 됨</li>
     *   <li>AC0052면: trim한 accountName 기준으로 중복 불가(이름 미입력은 빈 문자열로 통일해 서로 중복)</li>
     * </ul>
     * Measure 헤더의 measureAccountCode와 plan accountCode가 같아도 됨(검사 대상은 plan 행만).
     */
    public void assertNoDuplicatePotentialPlanAccounts(List<PotentialPlanAccountCheckRow> planRows) {
        if (planRows == null || planRows.isEmpty()) {
            return;
        }
        Set<String> seenNonOthersKpisChildCodes = new HashSet<>();
        Set<String> seenOthersKpisChildNames = new HashSet<>();
        for (PotentialPlanAccountCheckRow row : planRows) {
            if (row == null || !StringUtils.hasText(row.accountCode())) {
                continue;
            }
            String code = row.accountCode().trim();
            if (OTHERS_KPIS_CHILD_CODE.equals(code)) {
                String nameKey = row.accountName() != null ? row.accountName().trim() : "";
                if (!seenOthersKpisChildNames.add(nameKey)) {
                    throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE,
                            "measureAccountCode: " + code + ", measureAccountName: " + nameKey);
                }
                continue;
            }
            if (!seenNonOthersKpisChildCodes.add(code)) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE,
                        "measureAccountCode: " + code);
            }
        }
    }

    /**
     * 실행 Potential 저장 요청: 같은 {@code year} 안에 동일 계정이 두 줄 이상이면 안 됨.
     * <ul>
     *   <li>일반: 키 = trim(measureAccountCode) + 연도</li>
     *   <li>AC0052: 키 = 코드 + trim(measureAccountName) + 연도 (이름 미입력은 빈 문자열로 통일)</li>
     * </ul>
     * {@code measureAccountCode}가 비어 있으면 해당 행은 중복 판정에서 제외(다른 검증에서 처리).
     */
    public void assertNoDuplicatePotentialExecutionRowsPerYear(List<SavePotentialExecutionItemRequest> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        Set<String> seen = new HashSet<>();
        for (SavePotentialExecutionItemRequest item : items) {
            if (item == null) {
                continue;
            }
            String key = potentialExecutionRowDedupeKey(item);
            if (key == null) {
                continue;
            }
            if (!seen.add(key)) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_DUPLICATE,
                        "measureAccountCode+year: " + key.replace('\u0001', '|'));
            }
        }
    }

    private static String potentialExecutionRowDedupeKey(SavePotentialExecutionItemRequest item) {
        if (!StringUtils.hasText(item.getMeasureAccountCode())) {
            return null;
        }
        String code = item.getMeasureAccountCode().trim();
        String yearPart = item.getYear() != null ? item.getYear().toString() : "null";
        if (OTHERS_KPIS_CHILD_CODE.equals(code)) {
            String name = item.getMeasureAccountName() != null ? item.getMeasureAccountName().trim() : "";
            return OTHERS_KPIS_CHILD_CODE + "\u0001" + name + "\u0001" + yearPart;
        }
        return code + "\u0001" + yearPart;
    }

    private void assertPresentInActiveLookup(Long nodeBusinessId, String code) {
        List<MeasureAccount> active = lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId);
        boolean found = active.stream().anyMatch(a -> code.equals(a.getCode()));
        if (!found) {
            throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                    "measureAccountCode: " + code);
        }
    }

    /** 활성 lookup에 있고 {@code level = 2}인 코드만 허용 — 부모(level 1) 및 미등록 코드는 전부 거부 */
    private void assertEachIsActiveIntermediate(Long nodeBusinessId, Set<String> codes) {
        List<MeasureAccount> active = lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId);
        Map<String, MeasureAccount> byCode = active.stream()
                .collect(Collectors.toMap(MeasureAccount::getCode, a -> a, (a, b) -> a));
        for (String code : codes) {
            MeasureAccount acc = byCode.get(code);
            if (acc == null) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                        "measureAccountCode: " + code);
            }
            Integer level = acc.getLevel();
            if (level == null || level != INTERMEDIATE_LEVEL) {
                throw new CustomApiException(BaseErrorCode.POTENTIAL_ACCOUNT_CODE_INVALID,
                        "measureAccountCode: " + code);
            }
        }
    }
}
