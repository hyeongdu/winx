package com.lge.winx.biz.measure.massupload.application.validate;

import com.lge.winx.biz.measure.massupload.application.constants.MassUploadErrorCode;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadPotentialAccountRules;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.potential.application.domain.PotentialValidator;
import com.lge.winx.biz.measure.task.domain.TaskValidator;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * DB 조회가 없어도 판정 가능한 "시트 내부" 검증 + 일부 사전 수집(통화/기간)을 수행한다.
 * <p>
 * - 중복/헤더 충돌/기간 밖 입력 등은 초기에 컷하여 이후 단계 복잡도를 낮춘다.
 * - key별 통화/기간 정보는 이후 교차 검증에서 재사용된다.
 * </p>
 */
final class MassUploadSheetOnlyValidator {

    /** 동일 사업 배치 로드 결과(tracking_id → Measure). Potential 연도 구간 등에 사용 */
    private final Map<String, NodeMeasure> measuresByTrackingId;

    MassUploadSheetOnlyValidator(Map<String, NodeMeasure> measuresByTrackingId) {
        this.measuresByTrackingId = measuresByTrackingId != null ? measuresByTrackingId : Map.of();
    }

    SheetOnlyOutput validate(Long nodeBusinessId,
                             Map<String, MeasureTaskPotentialDto> map,
                             MassUploadParseResult parseResult,
                             MassUploadValidationCollector out) {
        // --- Phase B: 시트 단독 규칙 + 교차 검증용 사전 수집 (실패 시 out에 notApplied 누적) ---
        // 1) Measure 시트 원본(parseResult): 동일 Measure ID / Mapping code 중복 → 해당 행 notApplied.
        //    키(trackingId 또는 mapping code 문자열)별 Currency도 수집 → 이후 Measure↔Potential 통화 대조에 사용.
        MeasureSheetPhaseResult measure = validateMeasureSheet(parseResult, out);
        // 2) Task 시트(map 기준): 같은 그룹 키 안에서 Task trackingId 중복 → 중복 행 notApplied.
        //    반환 Set은 "key|taskRowNum" 형태 → 이후 applied에서 Task 행 제외할 때 사용.
        Set<String> taskDuplicateKeyRows = validateTaskSheet(map, out);
        // 3) Potential 시트: 같은 키 내 Account(Medium) 중복 → 해당 행 notApplied (§3.8.1).
        //    키별로 Potential에 등장한 통화 집합도 수집(이후 MassUploadValidationService에서 Measure 통화와 대조).
        PotentialAccount2PhaseResult potentialAcct = validatePotentialAccount2AndCurrency(map, out);
        // 3b) Potential 시트: 그룹 키별 Currency 필수·동일 코드(정규화 후) 검증 → 키별 통일 통화 스냅샷
        Map<String, String> keyToUnifiedPotentialCurrency = validatePotentialCurrencyUnification(map, out);
        // 4) Potential 연도: DB Measure 기간(또는 시트상 추정) 대비 연도가 범위 밖이면 해당 Potential 행 notApplied.
        //    키별 허용 연도 구간은 이후 로직 참조용으로 함께 반환.
        PotentialYearPhaseResult year = validatePotentialYearBounds(nodeBusinessId, map, out);
        // 위 스냅샷은 MassUploadValidationContext에 실리고, MassUploadValidationService에서
        // 통화 일치·duplicateMeasureIds 스킵·Task/Potential applied 필터 등에 쓰인다.
        return new SheetOnlyOutput(
                measure.duplicateMeasureIds(),
                taskDuplicateKeyRows,
                potentialAcct.potentialAccount2DuplicateKeyRows(),
                year.potentialYearOutKeyRows(),
                measure.keyToMeasureCurrency(),
                potentialAcct.keyToPotentialCurrencies(),
                keyToUnifiedPotentialCurrency,
                year.keyToYearRange()
        );
    }

    /** Measure 시트: ID·Mapping code 중복, 키별 통화 수집. */
    private MeasureSheetPhaseResult validateMeasureSheet(MassUploadParseResult parseResult, MassUploadValidationCollector out) {
        List<MeasureUploadRowDto> measureRows = parseResult.getMeasureRows() != null ? parseResult.getMeasureRows() : List.of();

        // Measure ID / Mapping code 각각 → 해당 값이 등장한 데이터 행 번호 목록(중복 판별용)
        Map<String, List<Integer>> measureIdToRows = new LinkedHashMap<>();
        Map<String, List<Integer>> mappingCodeToRows = new LinkedHashMap<>();
        // Map 키(= 추후 그룹 키와 동일)별 Currency. 같은 키가 여러 행이면 뒤 행 값으로 덮어씀(put)
        Map<String, String> keyToMeasureCurrency = new LinkedHashMap<>();

        // 한 번 순회하며 ID·코드별 행 번호 누적 + 통화 스냅샷
        for (MeasureUploadRowDto row : measureRows) {
            String mid = cell(row, MassUploadHeader.MEASURE_ID);
            String mcode = cell(row, MassUploadHeader.MAPPING_CODE);
            String cur = cell(row, MassUploadHeader.CURRENCY);
            if (mid != null && !mid.isBlank()) {
                String key = mid.trim();
                measureIdToRows.computeIfAbsent(key, k -> new ArrayList<>()).add(row.getRowNumber());
                if (cur != null && !cur.isBlank()) {
                    keyToMeasureCurrency.put(key, cur.trim());
                }
            }
            // 신규 행은 Measure ID 없이 Mapping code만 있는 경우가 있음 → 별도 맵
            if (mcode != null && !mcode.isBlank()) {
                String key = mcode.trim();
                mappingCodeToRows.computeIfAbsent(key, k -> new ArrayList<>()).add(row.getRowNumber());
                if (cur != null && !cur.isBlank()) {
                    keyToMeasureCurrency.put(key, cur.trim());
                }
            }
        }

        // 동일 Measure ID가 2행 이상 → 해당 ID가 붙은 모든 행 notApplied + 이후 교차 검증에서 키 스킵용 Set
        Set<String> duplicateMeasureIds = new HashSet<>();
        for (Map.Entry<String, List<Integer>> e : measureIdToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                duplicateMeasureIds.add(e.getKey());
                MassUploadErrorCode err = MassUploadErrorCode.MEASURE_ID_DUPLICATE_IN_SHEET;
                for (Integer rowNum : e.getValue()) {
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, err, e.getKey()));
                }
            }
        }

        // 동일 Mapping code가 2행 이상 → 해당 코드가 붙은 모든 행 notApplied (Measure ID 중복과 동일)
        for (Map.Entry<String, List<Integer>> e : mappingCodeToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                MassUploadErrorCode err = MassUploadErrorCode.MAPPING_CODE_DUPLICATE_IN_SHEET;
                for (Integer rowNum : e.getValue()) {
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MAPPING_CODE, err, e.getKey()));
                }
            }
        }

        return new MeasureSheetPhaseResult(duplicateMeasureIds, keyToMeasureCurrency);
    }

    /**
     * Task Upload 시트: Map 키(= 한 Measure 스코프)마다 Task trackingId 중복 검사.
     * <p>
     * 다른 그룹 키에 동일 trackingId 문자열이 있어도 서로 무관하다. 비어 있는 trackingId는 {@link TaskValidator}에서 제외된다.
     * </p>
     *
     * @return 교차 검증·applied에서 Task 행을 빼기 위한 키 집합. 요소 형식 {@code "그룹키|Task시트데이터행번호"}
     */
    private static Set<String> validateTaskSheet(Map<String, MeasureTaskPotentialDto> map, MassUploadValidationCollector out) {
        // 이후 교차 검증(MassUploadValidationService)에서 applied 에 Task 넣을 때 해당 행 제외에 사용
        Set<String> taskDuplicateKeyRows = new HashSet<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String measureKey = entry.getKey();
            // ref=엑셀 데이터 행 번호, 값=TASK_TRACKING_ID 셀 → 스코프 내 중복 trackingId(trim)만 맵으로 반환
            Map<String, List<Integer>> duplicates = TaskValidator.findDuplicateTrackingIds(
                    entry.getValue().getTaskRows(),
                    TaskUploadRowDto::getRowNumber,
                    row -> cellTask(row, MassUploadHeader.TASK_TRACKING_ID));
            if (!duplicates.isEmpty()) {
                // 동일 키의 Measure 행도 적용 제외(교차 검증에서 isNotAppliedRow 로 Measure 스킵)
                addMeasureRowNotAppliedDueToChildSheetIfNeeded(
                        measureKey, entry.getValue().getMeasureRow(), out, MassUploadErrorCode.MEASURE_ROW_NOT_APPLIED_DUE_TO_TASK_SHEET);
                // 중복에 관여한 Task 행 전부 notApplied + taskDuplicateKeyRows 에 누적
                for (Map.Entry<String, List<Integer>> dup : duplicates.entrySet()) {
                    String taskIdPart = dup.getKey();
                    for (Integer rowNum : dup.getValue()) {
                        taskDuplicateKeyRows.add(measureKey + "|" + rowNum);
                        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, rowNum, MassUploadHeader.TASK_TRACKING_ID,
                                MassUploadErrorCode.TASK_TRACKING_ID_DUPLICATE_IN_SHEET, taskIdPart));
                    }
                }
            }
        }
        return taskDuplicateKeyRows;
    }

    /**
     * Task·Potential 등 하위 시트 검증 실패 시 동일 그룹 키의 Measure Upload 행도 notApplied에 넣는다.
     * 이미 Measure 행이 다른 사유로 실패한 경우는 중복 항목을 넣지 않는다.
     *
     * @param measureNotAppliedErrorCode 응답에 노출할 코드(Task 전용 / Potential 전용 등)
     */
    private static void addMeasureRowNotAppliedDueToChildSheetIfNeeded(
            String measureKey,
            MeasureUploadRowDto measureRow,
            MassUploadValidationCollector out,
            MassUploadErrorCode measureNotAppliedErrorCode) {
        if (measureRow == null
                || out.isNotAppliedRow(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, measureRow.getRowNumber())) {
            return;
        }
        String mid = cell(measureRow, MassUploadHeader.MEASURE_ID);
        String mcode = cell(measureRow, MassUploadHeader.MAPPING_CODE);
        String field = (mid != null && !mid.isBlank()) ? MassUploadHeader.MEASURE_ID : MassUploadHeader.MAPPING_CODE;
        String value = (mid != null && !mid.isBlank()) ? mid
                : (mcode != null && !mcode.isBlank() ? mcode : measureKey);
        out.addNotApplied(notApplied(
                MassUploadExcelParser.SHEET_MEASURE_UPLOAD,
                measureRow.getRowNumber(),
                field,
                measureNotAppliedErrorCode,
                value));
    }

    /** Potential 시트: Account(Medium) 중복(그룹 키별), 키별 Potential 통화 집합 수집. */
    private static PotentialAccount2PhaseResult validatePotentialAccount2AndCurrency(
            Map<String, MeasureTaskPotentialDto> map,
            MassUploadValidationCollector out) {
        // 그룹 키 → (중복 판별 키 → 그 값이 등장한 행 번호들). Account(Medium) 비어 있으면 중복 판정에서 제외.
        Map<String, Map<String, List<Integer>>> keyToAccount2TextRows = new LinkedHashMap<>();
        // 그룹 키 → Potential 시트에 등장한 통화 값 집합(빈 값 제외). 이후 Measure 통화와 교차 검증할 때 사용.
        Map<String, Set<String>> keyToPotentialCurrencies = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            for (PotentialUploadRowDto row : entry.getValue().getPotentialRows()) {
                String accountLarge = cellPotential(row, MassUploadHeader.ACCOUNT_LARGE);
                String account2 = cellPotential(row, MassUploadHeader.ACCOUNT2);
                if (account2 != null && !account2.isBlank()) {
                    String dedupeKey;
                    if (MassUploadPotentialAccountRules.isOthersKpisAccountLarge(accountLarge)) {
                        // Others(KPIs): Account(Medium) 은 name 식별 — 완전 동일 문자열(trim 후, 대소문자 구분)
                        dedupeKey = "O|" + account2.trim();
                    } else {
                        // 일반: 코드/name_en lookup 전제 — 소문자 정규화로 동일 의미 중복 방지
                        dedupeKey = "N|" + account2.trim().toLowerCase();
                    }
                    keyToAccount2TextRows
                            .computeIfAbsent(key, k -> new LinkedHashMap<>())
                            .computeIfAbsent(dedupeKey, k -> new ArrayList<>())
                            .add(row.getRowNumber());
                }
                String potentialCurrency = cellPotential(row, MassUploadHeader.CURRENCY);
                if (potentialCurrency != null && !potentialCurrency.isBlank()) {
                    keyToPotentialCurrencies
                            .computeIfAbsent(key, k -> new HashSet<>())
                            .add(potentialCurrency.trim());
                }
            }
        }
        // 같은 그룹·같은 중복 판별 키가 2행 이상 → 해당 행 전부 notApplied + applied 제외용 "key|rowNum"
        Set<String> potentialAccount2DuplicateKeyRows = new HashSet<>();
        for (Map.Entry<String, Map<String, List<Integer>>> e : keyToAccount2TextRows.entrySet()) {
            String key = e.getKey();
            boolean hasAccount2Duplicate = e.getValue().values().stream().anyMatch(rows -> rows.size() > 1);
            if (hasAccount2Duplicate) {
                MeasureTaskPotentialDto dto = map.get(key);
                if (dto != null) {
                    addMeasureRowNotAppliedDueToChildSheetIfNeeded(
                            key, dto.getMeasureRow(), out, MassUploadErrorCode.MEASURE_ROW_NOT_APPLIED_DUE_TO_POTENTIAL_SHEET);
                }
            }
            for (Map.Entry<String, List<Integer>> valueEntry : e.getValue().entrySet()) {
                List<Integer> rowsForAccount2 = valueEntry.getValue();
                if (rowsForAccount2.size() > 1) {
                    for (Integer rowNum : rowsForAccount2) {
                        potentialAccount2DuplicateKeyRows.add(key + "|" + rowNum);
                        out.addNotApplied(notApplied(
                                MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                                rowNum,
                                MassUploadHeader.ACCOUNT2,
                                MassUploadErrorCode.POTENTIAL_ACCOUNT2_DUPLICATE_IN_SHEET,
                                stripAccountMediumDedupeKeyForMessage(valueEntry.getKey())
                        ));
                    }
                }
            }
        }
        return new PotentialAccount2PhaseResult(potentialAccount2DuplicateKeyRows, keyToPotentialCurrencies);
    }

    /**
     * Potential 시트만 Currency를 갖는 포맷: 그룹 키마다 (1) 비어 있지 않을 것 (2) 파싱 가능할 것 (3) 행 간 동일 코드일 것.
     */
    private static Map<String, String> validatePotentialCurrencyUnification(
            Map<String, MeasureTaskPotentialDto> map,
            MassUploadValidationCollector out) {
        Map<String, String> keyToUnified = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            List<PotentialUploadRowDto> rows = entry.getValue().getPotentialRows();
            if (rows == null || rows.isEmpty()) {
                continue;
            }
            List<String> normalizedCodes = new ArrayList<>();
            boolean rowLevelError = false;
            for (PotentialUploadRowDto row : rows) {
                if (row == null) {
                    rowLevelError = true;
                    continue;
                }
                if (out.isNotAppliedRow(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber())) {
                    continue;
                }
                String raw = cellPotential(row, MassUploadHeader.CURRENCY);
                if (raw == null || raw.isBlank()) {
                    rowLevelError = true;
                    out.addNotApplied(notApplied(
                            MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                            row.getRowNumber(),
                            MassUploadHeader.CURRENCY,
                            MassUploadErrorCode.POTENTIAL_CURRENCY_REQUIRED,
                            raw));
                    addMeasureRowNotAppliedDueToChildSheetIfNeeded(
                            key, entry.getValue().getMeasureRow(), out, MassUploadErrorCode.MEASURE_ROW_NOT_APPLIED_DUE_TO_POTENTIAL_SHEET);
                    continue;
                }
                String code = MassUploadCurrencyResolver.toCurrencyCode(raw);
                if (code == null || code.isBlank()) {
                    rowLevelError = true;
                    out.addNotApplied(notApplied(
                            MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                            row.getRowNumber(),
                            MassUploadHeader.CURRENCY,
                            MassUploadErrorCode.POTENTIAL_CURRENCY_INVALID,
                            raw));
                    addMeasureRowNotAppliedDueToChildSheetIfNeeded(
                            key, entry.getValue().getMeasureRow(), out, MassUploadErrorCode.MEASURE_ROW_NOT_APPLIED_DUE_TO_POTENTIAL_SHEET);
                    continue;
                }
                normalizedCodes.add(code);
            }
            if (rowLevelError) {
                continue;
            }
            if (normalizedCodes.isEmpty()) {
                continue;
            }
            List<String> distinct = normalizedCodes.stream().distinct().toList();
            if (distinct.size() > 1) {
                for (PotentialUploadRowDto row : rows) {
                    if (row == null || out.isNotAppliedRow(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber())) {
                        continue;
                    }
                    out.addNotApplied(notApplied(
                            MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                            row.getRowNumber(),
                            MassUploadHeader.CURRENCY,
                            MassUploadErrorCode.POTENTIAL_CURRENCY_INCONSISTENT_IN_GROUP,
                            cellPotential(row, MassUploadHeader.CURRENCY)));
                }
                addMeasureRowNotAppliedDueToChildSheetIfNeeded(
                        key, entry.getValue().getMeasureRow(), out, MassUploadErrorCode.MEASURE_ROW_NOT_APPLIED_DUE_TO_POTENTIAL_SHEET);
                continue;
            }
            keyToUnified.put(key, distinct.get(0));
        }
        return keyToUnified;
    }

    /**
     * Potential Upload 시트: 컬럼명이 연도(또는 Y2024 형태)로 해석되는 칸에 값이 있을 때,
     * 그 연도가 해당 키의 Measure 허용 기간[start,end] 밖이면 notApplied.
     * <p>
     * 1차 패스: 그룹 키별 허용 연도 구간을 {@code keyToYearRange}에 채운다.
     * 기존 Measure(Measure ID 있음)는 DB {@link NodeMeasure}의 start/end 연도, 신규 행(ID 없음)은 Measure 시트 Start Year / End Year 셀을 사용한다.
     * Measure 행이 없거나 구간을 못 정하면 해당 키는 2차에서 스킵된다.
     * </p>
     * <p>
     * 2차 패스: Potential 행·동적 컬럼을 돌며
     * {@link PotentialValidator#isPotentialYearOutsideMeasurePeriodWithMeaningfulValue(int, int, int, String)} 로
     * 위반 여부를 판단한다. 위반 시 Potential notApplied + 동일 키 Measure 행도
     * {@link #addMeasureRowNotAppliedDueToChildSheetIfNeeded}로 제외한다.
     * 한 Potential 행에서 컬럼 순서상 첫 위반 칸만 잡고 {@code break}로 그 행의 나머지 컬럼은 추가 검사하지 않는다.
     * </p>
     *
     * @return {@code potentialYearOutKeyRows}({@code "그룹키|행번호"}), {@code keyToYearRange}(후속 교차 검증용)
     */
    private PotentialYearPhaseResult validatePotentialYearBounds(
            Long nodeBusinessId,
            Map<String, MeasureTaskPotentialDto> map,
            MassUploadValidationCollector out) {
        // --- 1) 키별 허용 연도 구간 [start, end] ---
        Map<String, int[]> keyToYearRange = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            MeasureUploadRowDto measureRow = entry.getValue().getMeasureRow();
            if (measureRow == null) {
                // Measure 시트에 해당 키 행 없음 + Task/Potential만: 그룹 키가 tracking_id이면 DB Measure 기간으로 Potential 연도 검증
                if (key != null && !key.isBlank()) {
                    Optional<NodeMeasure> orphanOpt = Optional.ofNullable(measuresByTrackingId.get(key.trim()));
                    if (orphanOpt.isPresent() && nodeBusinessId != null && nodeBusinessId.equals(orphanOpt.get().getNodeBusinessId())) {
                        NodeMeasure m = orphanOpt.get();
                        if (m.getStartYear() != null && m.getEndYear() != null) {
                            keyToYearRange.put(key, new int[]{m.getStartYear(), m.getEndYear()});
                        }
                    }
                }
                continue;
            }
            String measureId = cell(measureRow, MassUploadHeader.MEASURE_ID);
            if (measureId != null && !measureId.isBlank()) {
                // 기존 Measure: 배치 맵에 있고 같은 사업이면 저장된 Start/End Year 사용
                Optional<NodeMeasure> measureOpt = Optional.ofNullable(measuresByTrackingId.get(measureId.trim()));
                if (measureOpt.isPresent() && nodeBusinessId != null && nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
                    NodeMeasure m = measureOpt.get();
                    if (m.getStartYear() != null && m.getEndYear() != null) {
                        keyToYearRange.put(key, new int[]{m.getStartYear(), m.getEndYear()});
                    }
                }
            } else {
                // 신규(Measure ID 없음): Measure 시트의 Start Year / End Year로 구간 결정
                Integer startY = parseYear(cell(measureRow, MassUploadHeader.START_YEAR));
                Integer endY = parseYear(cell(measureRow, MassUploadHeader.END_YEAR));
                if (startY != null && endY != null) {
                    keyToYearRange.put(key, new int[]{startY, endY});
                }
            }
        }
        // --- 2) Potential 동적 연도 컬럼 vs 허용 구간 ---
        // 이후 교차 검증에서 Potential 행 제외할 때 사용 ("key|rowNum")
        Set<String> potentialYearOutKeyRows = new HashSet<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            int[] range = keyToYearRange.get(key);
            if (range == null) {
                continue;
            }
            int startYear = range[0];
            int endYear = range[1];
            for (PotentialUploadRowDto row : entry.getValue().getPotentialRows()) {
                if (row.getCells() == null) {
                    continue;
                }
                for (String colName : row.getCells().keySet()) {
                    Integer year = parseYear(colName);
                    if (year == null) {
                        continue;
                    }
                    String val = row.getCells().get(colName);
                    if (PotentialValidator.isPotentialYearOutsideMeasurePeriodWithMeaningfulValue(
                            year, startYear, endYear, val)) {
                        potentialYearOutKeyRows.add(key + "|" + row.getRowNumber());
                        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), colName,
                                MassUploadErrorCode.POTENTIAL_YEAR_OUT_OF_MEASURE_PERIOD, val));
                        addMeasureRowNotAppliedDueToChildSheetIfNeeded(
                                key,
                                entry.getValue().getMeasureRow(),
                                out,
                                MassUploadErrorCode.MEASURE_ROW_NOT_APPLIED_DUE_TO_POTENTIAL_SHEET);
                        break;
                    }
                }
            }
        }
        return new PotentialYearPhaseResult(potentialYearOutKeyRows, keyToYearRange);
    }

    record SheetOnlyOutput(
            Set<String> duplicateMeasureIds,
            Set<String> taskDuplicateKeyRows,
            Set<String> potentialAccount2DuplicateKeyRows,
            Set<String> potentialYearOutKeyRows,
            Map<String, String> keyToMeasureCurrency,
            Map<String, Set<String>> keyToPotentialCurrencies,
            Map<String, String> keyToUnifiedPotentialCurrency,
            Map<String, int[]> keyToYearRange
    ) {
    }

    private record MeasureSheetPhaseResult(Set<String> duplicateMeasureIds, Map<String, String> keyToMeasureCurrency) {
    }

    private record PotentialAccount2PhaseResult(
            Set<String> potentialAccount2DuplicateKeyRows,
            Map<String, Set<String>> keyToPotentialCurrencies
    ) {
    }

    private record PotentialYearPhaseResult(Set<String> potentialYearOutKeyRows, Map<String, int[]> keyToYearRange) {
    }

    /** 중복 판별 키({@code O|…} / {@code N|…})에서 사용자 메시지용 Account(Medium) 표시 문자열만 추출 */
    private static String stripAccountMediumDedupeKeyForMessage(String dedupeKey) {
        if (dedupeKey == null || dedupeKey.length() < 3) {
            return dedupeKey;
        }
        if (dedupeKey.startsWith("O|") || dedupeKey.startsWith("N|")) {
            return dedupeKey.substring(2);
        }
        return dedupeKey;
    }

    private static String cell(MeasureUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    private static String cellTask(TaskUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    private static String cellPotential(PotentialUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    private static Integer parseYear(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String v = s.trim();
        if (v.length() >= 4 && (v.charAt(0) == 'Y' || v.charAt(0) == 'y')) {
            v = v.substring(1).trim();
        }
        if (v.length() != 4) {
            return null;
        }
        try {
            int y = Integer.parseInt(v);
            return (y >= 1900 && y <= 2100) ? y : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto notApplied(
            String sheet,
            Integer row,
            String field,
            MassUploadErrorCode errorCode,
            String value
    ) {
        return com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto.builder()
                .sheet(sheet)
                .row(row)
                .field(field)
                .errorCode(errorCode.getCode())
                .message(errorCode.getDefaultMessage())
                .value(value)
                .actionHint(errorCode.getActionHint())
                .trackingId(null)
                .mappingCode(null)
                .build();
    }

    private static com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto notApplied(
            String sheet,
            Integer row,
            String field,
            MassUploadErrorCode errorCode,
            String value,
            String trackingId,
            String mappingCode
    ) {
        return com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto.builder()
                .sheet(sheet)
                .row(row)
                .field(field)
                .errorCode(errorCode.getCode())
                .message(errorCode.getDefaultMessage())
                .value(value)
                .actionHint(errorCode.getActionHint())
                .trackingId(trackingId)
                .mappingCode(mappingCode)
                .build();
    }
}

