package com.lge.winx.biz.measure.massupload.application.validate;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadErrorCode;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mass Upload 검증 서비스.
 * <p>파싱·Map 구성 결과를 받아 Measure/Task/Potential 행별로 검증한 뒤, 적용 가능 건(applied)과
 * 불가 건(notApplied)을 구분해 반환한다. DB에는 쓰지 않으며, 통과한 건만 이후 Apply 단계에서 반영된다.</p>
 *
 * <p>검증 순서:</p>
 * <ol>
 *   <li>Measure 시트: Measure ID·Mapping Code 중복, Task/Potential 시트 내 키 중복</li>
 *   <li>Potential: 연도가 Measure 기간 밖인지</li>
 *   <li>키별: Measure 존재·사업 소속, 신규 행 Mapping Code 필수, OH Account 유효, Module 존재·staffing 완료</li>
 * </ol>
 * <p><b>검증 기준:</b></p>
 * <ul>
 *   <li><b>DB에 등록된 것</b> (Measure ID 있음): DB 데이터와 시트를 함께 봐서 판단.</li>
 *   <li><b>새로 생성하는 것</b> (Measure ID 없음): 시트로만 검증.</li>
 * </ul>
 * <p><b>레벨 규칙:</b></p>
 * <ol>
 *   <li>레벨 하향 불가 (시트에서 현재보다 낮은 레벨 입력 시 notApplied).</li>
 *   <li>레벨 상승은 가능하나, 해당 레벨 필수값(Measure 행·Task 1개·Potential 1개 등)이 없으면 notApplied.</li>
 *   <li>IL1 단계에서는 Task·Potential 시트에 Act/FC 데이터 입력 불가 (Plan만 허용). Act/FC 입력 시 notApplied.</li>
 *   <li>IL3, IL4는 Mass Upload에서 입력·수정 불가. 시트에 IL3/IL4 입력 시 notApplied. DB가 이미 IL3/IL4인 Measure도 수정 불가(notApplied).</li>
 *   <li>IL0 단계에서는 시트의 Status가 Not Started만 허용. 다른 값(Started, Completed 등) 입력 시 notApplied.</li>
 * </ol>
 * <p><b>레벨 필수 조건 판단:</b> 신규 등록은 시트로만 판단. Measure ID 있는 행은 시트 또는 DB 중 하나만 충족해도 허용.</p>
 */
@Service
@RequiredArgsConstructor
public class MassUploadValidationService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final NodeTreeQueryPort nodeTreeQueryPort;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;

    /**
     * 파싱·Map 구성 결과를 검증하여 적용 가능/불가 목록을 반환한다.
     *
     * @param nodeBusinessId 사업 ID (Measure 소속·Module·OH Account 조회에 사용)
     * @param map            MapBuilder 결과. 키=Measure ID 또는 Mapping code, 값=해당 Measure 행 + Task/Potential 행 목록
     * @param parseResult    파싱 결과 (중복 검사는 시트 원본 행 번호 기준)
     * @return appliedItems(적용 대상), notAppliedItems(오류·제외 대상). 스펙 6.1 응답 생성에 사용
     */
    public MassUploadValidationResult validate(Long nodeBusinessId,
                                                Map<String, MeasureTaskPotentialDto> map,
                                                MassUploadParseResult parseResult) {
        List<MassUploadAppliedItemDto> appliedItems = new ArrayList<>();
        List<MassUploadNotAppliedItemDto> notAppliedItems = new ArrayList<>();

        if (map == null || map.isEmpty()) {
            return MassUploadValidationResult.builder()
                    .appliedItems(appliedItems)
                    .notAppliedItems(notAppliedItems)
                    .build();
        }

        // OH Account 검증용: account level 2 중 AC0052 제외한 코드 Set + nameEn→code Map
        Set<String> ohAccountValidCodes = buildOhAccountValidCodes(nodeBusinessId);
        Map<String, String> ohAccountNameEnToCode = buildOhAccountNameEnToCodeMap(nodeBusinessId);

        // Module 검증용: 사업별 활성·비tmp 모듈 목록 → 이름(trim 소문자) → NodeModule
        Map<String, NodeModule> moduleByName = buildModuleByNameMap(nodeBusinessId);
        // Potential Account2 검증용: Measure Account lookup 맵(name_en → MeasureAccount)
        Map<String, MeasureAccount> accountByNameEn = buildAccountByNameEnMap(nodeBusinessId);

        // ----- 1) Measure 시트: Measure ID·Mapping Code 중복 수집 (스펙 1-1, 1-2) -----
        List<MeasureUploadRowDto> measureRows = parseResult.getMeasureRows() != null ? parseResult.getMeasureRows() : List.of();

        Map<String, List<Integer>> measureIdToRows = new LinkedHashMap<>();
        Map<String, List<Integer>> mappingCodeToRows = new LinkedHashMap<>();
        // 키(Measure ID 또는 Mapping Code) → Measure Upload 시트 Currency
        Map<String, String> keyToMeasureCurrency = new LinkedHashMap<>();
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
            if (mcode != null && !mcode.isBlank()) {
                String key = mcode.trim();
                mappingCodeToRows.computeIfAbsent(key, k -> new ArrayList<>()).add(row.getRowNumber());
                if (cur != null && !cur.isBlank()) {
                    keyToMeasureCurrency.put(key, cur.trim());
                }
            }
        }

        // 동일 Measure ID 2행 이상 → 해당 행 전부 notApplied (스펙 1-1). 해당 ID는 applied 대상에서 제외.
        Set<String> duplicateMeasureIds = new HashSet<>();
        for (Map.Entry<String, List<Integer>> e : measureIdToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                duplicateMeasureIds.add(e.getKey());
                MassUploadErrorCode err = MassUploadErrorCode.MEASURE_ID_DUPLICATE_IN_SHEET;
                for (Integer rowNum : e.getValue()) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, err, e.getKey()));
                }
            }
        }

        // 동일 mappingCode 2행 이상 → 두 번째 이후 행만 notApplied (스펙 1-2, 첫 번째 행은 applied 가능)
        for (Map.Entry<String, List<Integer>> e : mappingCodeToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                MassUploadErrorCode err = MassUploadErrorCode.MAPPING_CODE_DUPLICATE_IN_SHEET;
                for (int i = 1; i < e.getValue().size(); i++) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, e.getValue().get(i), MassUploadHeader.MAPPING_CODE, err, e.getKey()));
                }
            }
        }

        // Measure Upload 시트: Cost Center와 Department 헤더가 둘 다 있으면 에러 (둘 중 하나만 사용 가능)
        if (!measureRows.isEmpty()) {
            Map<String, String> firstCells = measureRows.get(0).getCells();
            if (firstCells != null
                    && MassUploadCellUtil.hasHeader(firstCells, MassUploadHeader.COST_CENTER)
                    && MassUploadCellUtil.hasHeader(firstCells, MassUploadHeader.DEPARTMENT)) {
                for (MeasureUploadRowDto row : measureRows) {
                    String tid = cell(row, MassUploadHeader.MEASURE_ID);
                    String mcode = cell(row, MassUploadHeader.MAPPING_CODE);
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, row.getRowNumber(),
                            MassUploadHeader.COST_CENTER, MassUploadErrorCode.COST_CENTER_AND_DEPARTMENT_BOTH_PRESENT, null,
                            tid != null && !tid.isBlank() ? tid.trim() : null,
                            mcode != null && !mcode.isBlank() ? mcode.trim() : null));
                }
            }
        }

        // ----- 1b) Task 시트: 동일 Measure + 동일 Task trackingId 중복 수집 (스펙 2-4) -----
        Map<String, List<Integer>> taskKeyIdToRows = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            for (TaskUploadRowDto row : entry.getValue().getTaskRows()) {
                String taskId = cellTask(row, MassUploadHeader.TASK_TRACKING_ID);
                if (taskId == null || taskId.isBlank()) {
                    continue;
                }
                String composite = key + "|" + taskId.trim();
                taskKeyIdToRows.computeIfAbsent(composite, k -> new ArrayList<>()).add(row.getRowNumber());
            }
        }
        Set<String> taskDuplicateKeyRows = new HashSet<>();
        for (Map.Entry<String, List<Integer>> e : taskKeyIdToRows.entrySet()) {
            if (e.getValue().size() > 1) {
                String keyPart = e.getKey().substring(0, e.getKey().indexOf('|'));
                String taskIdPart = e.getKey().substring(e.getKey().indexOf('|') + 1);
                for (Integer rowNum : e.getValue()) {
                    taskDuplicateKeyRows.add(keyPart + "|" + rowNum);
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, rowNum, MassUploadHeader.TASK_TRACKING_ID, MassUploadErrorCode.TASK_TRACKING_ID_DUPLICATE_IN_SHEET, taskIdPart));
                }
            }
        }

        // 1c) Potential: 같은 Measure + 같은 Account2 텍스트 2행 이상 → 해당 행 전부 notApplied. 연도 기간 밖 (3-5a).
        // 같은 Measure + 같은 Account2 텍스트 중복 수집용
        Map<String, Map<String, List<Integer>>> keyToAccount2TextRows = new LinkedHashMap<>();
        // 키별 Potential 시트 Currency 수집 (통화 불일치 검사용)
        Map<String, Set<String>> keyToPotentialCurrencies = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            for (PotentialUploadRowDto row : entry.getValue().getPotentialRows()) {
                String account2 = cellPotential(row, MassUploadHeader.ACCOUNT2);
                if (account2 != null && !account2.isBlank()) {
                    String normalized = account2.trim().toLowerCase();
                    keyToAccount2TextRows
                            .computeIfAbsent(key, k -> new LinkedHashMap<>())
                            .computeIfAbsent(normalized, k -> new ArrayList<>())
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
        // 같은 Measure + 같은 Account2 텍스트 2행 이상 → 해당 행 전부 notApplied
        Set<String> potentialAccount2DuplicateKeyRows = new HashSet<>();
        for (Map.Entry<String, Map<String, List<Integer>>> e : keyToAccount2TextRows.entrySet()) {
            String key = e.getKey();
            for (Map.Entry<String, List<Integer>> valueEntry : e.getValue().entrySet()) {
                List<Integer> rowsForAccount2 = valueEntry.getValue();
                if (rowsForAccount2.size() > 1) {
                    for (Integer rowNum : rowsForAccount2) {
                        potentialAccount2DuplicateKeyRows.add(key + "|" + rowNum);
                        notAppliedItems.add(notApplied(
                                MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                                rowNum,
                                MassUploadHeader.ACCOUNT2,
                                MassUploadErrorCode.POTENTIAL_ACCOUNT2_DUPLICATE_IN_SHEET,
                                valueEntry.getKey()
                        ));
                    }
                }
            }
        }

        // ----- Potential 연도 검사용: 키별 Measure 기간(Start Year ~ End Year) 수집 -----
        // 기존 Measure는 DB 기준, 신규는 Measure 시트 셀(Start Year, End Year) 기준 (스펙 3-5a)
        Map<String, int[]> keyToYearRange = new LinkedHashMap<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            MeasureUploadRowDto measureRow = entry.getValue().getMeasureRow();
            if (measureRow == null) {
                continue;
            }
            String measureId = cell(measureRow, MassUploadHeader.MEASURE_ID);
            if (measureId != null && !measureId.isBlank()) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingId(measureId.trim());
                if (measureOpt.isPresent() && nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
                    NodeMeasure m = measureOpt.get();
                    if (m.getStartYear() != null && m.getEndYear() != null) {
                        keyToYearRange.put(key, new int[]{m.getStartYear(), m.getEndYear()});
                    }
                }
            } else {
                Integer startY = parseYear(cell(measureRow, MassUploadHeader.START_YEAR));
                Integer endY = parseYear(cell(measureRow, MassUploadHeader.END_YEAR));
                if (startY != null && endY != null) {
                    keyToYearRange.put(key, new int[]{startY, endY});
                }
            }
        }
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
                    if (year < startYear || year > endYear) {
                        String val = row.getCells().get(colName);
                        if (val != null && !val.isBlank() && !val.trim().equals("0")) {
                            potentialYearOutKeyRows.add(key + "|" + row.getRowNumber());
                            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), colName, MassUploadErrorCode.POTENTIAL_YEAR_OUT_OF_MEASURE_PERIOD, val));
                            break;
                        }
                    }
                }
            }
        }

        // ----- 2a) 키별 통화(Currency) 불일치 검증 -----
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            String measureCurrency = keyToMeasureCurrency.get(key);
            Set<String> potentialCurrencies = keyToPotentialCurrencies.getOrDefault(key, Set.of());
            if (measureCurrency != null && !measureCurrency.isBlank()
                    && !potentialCurrencies.isEmpty()
                    && potentialCurrencies.stream().anyMatch(c -> !measureCurrency.equals(c))) {
                for (PotentialUploadRowDto row : entry.getValue().getPotentialRows()) {
                    boolean already = notAppliedItems.stream().anyMatch(n ->
                            MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD.equals(n.getSheet())
                                    && n.getRow() != null
                                    && n.getRow().equals(row.getRowNumber()));
                    if (already) {
                        continue;
                    }
                    notAppliedItems.add(notApplied(
                            MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                            row.getRowNumber(),
                            MassUploadHeader.CURRENCY,
                            MassUploadErrorCode.MEASURE_CURRENCY_MISMATCH_BETWEEN_SHEETS,
                            cellPotential(row, MassUploadHeader.CURRENCY)
                    ));
                }
            }
        }

        // ----- 2b) 키별 검증: Measure 존재·소속, OH Account, Module, applied/notApplied 판단 -----
        // Potential Account2 DB 중복용: 같은 Measure + 같은 Account2 의미가 DB에 이미 존재하는 행들
        Set<String> potentialAccount2DuplicateWithDbKeyRows = new HashSet<>();
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            MeasureTaskPotentialDto dto = entry.getValue();
            MeasureUploadRowDto measureRow = dto.getMeasureRow();

            if (measureRow == null) {
                // Measure Upload 시트에 없는 키 (Task/Potential 시트에만 있음)
                // → DB Measure 통화와 Potential 통화 불일치 여부 먼저 확인 후, 기본 MEASURE_NOT_RESOLVED 처리
                Set<String> potentialCurrencies = keyToPotentialCurrencies.getOrDefault(key, Set.of());
                if (!potentialCurrencies.isEmpty()) {
                    Optional<NodeMeasure> measureOptForCurrency = massUploadMeasureQueryPort.findByTrackingId(key);
                    if (measureOptForCurrency.isPresent()) {
                        String dbCurrency = measureOptForCurrency.get().getCurrencyCode();
                        if (dbCurrency != null && !dbCurrency.isBlank()
                                && potentialCurrencies.stream().anyMatch(c -> !dbCurrency.equals(c))) {
                            for (PotentialUploadRowDto row : dto.getPotentialRows()) {
                                boolean already = notAppliedItems.stream().anyMatch(n ->
                                        MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD.equals(n.getSheet())
                                                && n.getRow() != null
                                                && n.getRow().equals(row.getRowNumber()));
                                if (already) {
                                    continue;
                                }
                                notAppliedItems.add(notApplied(
                                        MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                                        row.getRowNumber(),
                                        MassUploadHeader.CURRENCY,
                                        MassUploadErrorCode.MEASURE_CURRENCY_MISMATCH_WITH_DB,
                                        cellPotential(row, MassUploadHeader.CURRENCY)
                                ));
                            }
                            // 통화 불일치인 경우, 추가 검증 없이 다음 키로
                            continue;
                        }
                    }
                }
                // 통화 문제 없으면 기존대로 MEASURE_NOT_RESOLVED 처리
                addNotAppliedForTaskPotentialRows(dto, notAppliedItems);
                continue;
            }

            int rowNum = measureRow.getRowNumber();
            String measureId = cell(measureRow, MassUploadHeader.MEASURE_ID);
            String mappingCode = cell(measureRow, MassUploadHeader.MAPPING_CODE);
            boolean hasMeasureId = measureId != null && !measureId.isBlank();
            boolean hasMappingCode = mappingCode != null && !mappingCode.isBlank();
            String rowTrackingId = hasMeasureId ? measureId.trim() : null;
            String rowMappingCode = hasMappingCode ? mappingCode.trim() : null;

            // 동일 Measure ID가 2행 이상이면 전부 notApplied 처리했으므로 해당 키는 applied 제외
            if (hasMeasureId && duplicateMeasureIds.contains(measureId.trim())) {
                continue;
            }
            if (notAppliedItems.stream().anyMatch(n -> MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(n.getSheet()) && rowNum == n.getRow())) {
                continue;
            }
            if (isIl3OrIl4Requested(measureRow, rowNum, notAppliedItems, rowTrackingId, rowMappingCode)) {
                continue;
            }

            if (hasMeasureId) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingId(measureId.trim());
                if (measureOpt.isEmpty()) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_ID_NOT_FOUND, measureId, rowTrackingId, rowMappingCode));
                    continue;
                }
                if (!nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_ID_BUSINESS_MISMATCH, measureId, rowTrackingId, rowMappingCode));
                    continue;
                }
                if (isDbMeasureIl3OrIl4(measureOpt.get(), rowNum, notAppliedItems, rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isMeasureLevelDownAllowed(measureRow, rowNum, measureOpt.get(), notAppliedItems, rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isMeasureLevelUpAllowed(measureRow, rowNum, measureOpt.get(), dto, notAppliedItems, rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isOhAccountValid(measureRow, ohAccountValidCodes, ohAccountNameEnToCode, notAppliedItems, rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isModuleValid(measureRow, rowNum, moduleByName, notAppliedItems, rowTrackingId, rowMappingCode)) {
                    continue;
                }
                // 최종 레벨(요청 레벨이 있으면 그 값을 우선, 없으면 DB 레벨 기준)로 IL1 Act/FC 허용 여부 판단
                String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
                MeasureLevelCode requestedLevel = parseMeasureLevelCode(levelCell);
                String currentLevelCode = measureOpt.get().getMeasureLevelCode();
                MeasureLevelCode currentLevel = null;
                try {
                    if (currentLevelCode != null && !currentLevelCode.isBlank()) {
                        currentLevel = MeasureLevelCode.fromCode(currentLevelCode);
                    }
                } catch (Exception ignored) {
                    currentLevel = null;
                }
                String effectiveLevelCode = requestedLevel != null ? requestedLevel.getCode()
                        : (currentLevel != null ? currentLevel.getCode() : null);
                if (isIl1AndHasActFcData(effectiveLevelCode, dto, MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, notAppliedItems, rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isIl0StatusAllowed(measureRow, rowNum, MeasureLevelCode.IL0.getCode().equals(measureOpt.get().getMeasureLevelCode()), notAppliedItems, rowTrackingId, rowMappingCode)) {
                    continue;
                }
                // 기존 Measure의 DB Potential과 시트 Potential 간 Account2 의미 중복 검사
                addNotAppliedForPotentialAccount2DuplicateWithDb(
                        key,
                        dto,
                        measureOpt.get(),
                        accountByNameEn,
                        potentialYearOutKeyRows,
                        potentialAccount2DuplicateKeyRows,
                        potentialAccount2DuplicateWithDbKeyRows,
                        notAppliedItems
                );
                appliedItems.add(MassUploadAppliedItemDto.builder()
                        .sheet(MassUploadExcelParser.SHEET_MEASURE_UPLOAD)
                        .row(rowNum)
                        .mappingCode(hasMappingCode ? mappingCode.trim() : null)
                        .trackingId(measureId.trim())
                        .build());
                addAppliedForTaskPotentialRows(dto, key, measureId.trim(), appliedItems,
                        taskDuplicateKeyRows,
                        potentialYearOutKeyRows,
                        potentialAccount2DuplicateKeyRows, potentialAccount2DuplicateWithDbKeyRows);
            } else {
                // 신규 행: mappingCode 필수 (스펙 1-3). 레벨은 엑셀 시트로만 판단(DB 없음).
                if (!hasMappingCode) {
                    notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MAPPING_CODE, MassUploadErrorCode.MAPPING_CODE_REQUIRED_FOR_NEW_ROW, null, null, null));
                    continue;
                }
                if (!isOhAccountValid(measureRow, ohAccountValidCodes, ohAccountNameEnToCode, notAppliedItems, null, rowMappingCode)) {
                    continue;
                }
                if (!isModuleValid(measureRow, rowNum, moduleByName, notAppliedItems, null, rowMappingCode)) {
                    continue;
                }
                if (!isNewRowLevelRequirementMet(measureRow, rowNum, dto, notAppliedItems, null, rowMappingCode)) {
                    continue;
                }
                if (isIl1AndHasActFcDataForNewRow(measureRow, dto, rowNum, notAppliedItems, null, rowMappingCode)) {
                    continue;
                }
                MeasureLevelCode newRowLevel = parseMeasureLevelCode(cell(measureRow, MassUploadHeader.MEASURE_LEVEL));
                if (!isIl0StatusAllowed(measureRow, rowNum, MeasureLevelCode.IL0.equals(newRowLevel), notAppliedItems, null, rowMappingCode)) {
                    continue;
                }
                appliedItems.add(MassUploadAppliedItemDto.builder()
                        .sheet(MassUploadExcelParser.SHEET_MEASURE_UPLOAD)
                        .row(rowNum)
                        .mappingCode(mappingCode.trim())
                        .trackingId(null)
                        .build());
                addAppliedForTaskPotentialRows(dto, key, null, appliedItems,
                        taskDuplicateKeyRows,
                        potentialYearOutKeyRows,
                        potentialAccount2DuplicateKeyRows, potentialAccount2DuplicateWithDbKeyRows);
            }
        }

        // Task/Potential 전용: Measure 시트에 없고 시트에만 있는 키에 대한 notApplied는 위에서 addNotAppliedForTaskPotentialRows 로 처리됨.
        return MassUploadValidationResult.builder()
                .appliedItems(appliedItems)
                .notAppliedItems(notAppliedItems)
                .build();
    }

    /** Measure 검증 통과 시 해당 키의 Task/Potential 행 중 중복·연도기간 실패·Account2 중복 제외하고 applied에 추가 (스펙 2-4, 3-4, 3-5a) */
    private void addAppliedForTaskPotentialRows(MeasureTaskPotentialDto dto, String key, String trackingId,
                                                List<MassUploadAppliedItemDto> appliedItems,
                                                Set<String> taskDuplicateKeyRows,
                                                Set<String> potentialYearOutKeyRows,
                                                Set<String> potentialAccount2DuplicateKeyRows, Set<String> potentialAccount2DuplicateWithDbKeyRows) {
        String tid = trackingId;
        for (var row : dto.getTaskRows()) {
            if (taskDuplicateKeyRows.contains(key + "|" + row.getRowNumber())) {
                continue;
            }
            appliedItems.add(MassUploadAppliedItemDto.builder()
                    .sheet(MassUploadExcelParser.SHEET_TASK_UPLOAD)
                    .row(row.getRowNumber())
                    .mappingCode(null)
                    .trackingId(tid)
                    .build());
        }
        for (var row : dto.getPotentialRows()) {
            String keyRow = key + "|" + row.getRowNumber();
            if (potentialYearOutKeyRows.contains(keyRow)
                    || potentialAccount2DuplicateKeyRows.contains(keyRow)
                    || potentialAccount2DuplicateWithDbKeyRows.contains(keyRow)) {
                continue;
            }
            appliedItems.add(MassUploadAppliedItemDto.builder()
                    .sheet(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD)
                    .row(row.getRowNumber())
                    .mappingCode(null)
                    .trackingId(tid)
                    .build());
        }
    }

    /** Measure 시트에 해당 키가 없을 때, 그 키에 묶인 Task/Potential 행 전부 MEASURE_NOT_RESOLVED 로 notApplied 추가. */
    private void addNotAppliedForTaskPotentialRows(MeasureTaskPotentialDto dto, List<MassUploadNotAppliedItemDto> notAppliedItems) {
        MassUploadErrorCode err = MassUploadErrorCode.MEASURE_NOT_RESOLVED;
        for (var row : dto.getTaskRows()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), MassUploadHeader.MEASURE_ID, err, null));
        }
        for (var row : dto.getPotentialRows()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), MassUploadHeader.MEASURE_ID, err, null));
        }
    }

    /**
     * OH Account 검증용 유효 코드 Set.
     * account level 2 이면서 AC0052(Others KPIS Child)는 제외한 코드만 포함.
     */
    private Set<String> buildOhAccountValidCodes(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        String excludeCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        return list.stream()
                .filter(a -> a.getLevel() != null && a.getLevel() == 2)
                .filter(a -> !excludeCode.equals(a.getCode()))
                .map(MeasureAccount::getCode)
                .collect(Collectors.toSet());
    }

    /**
     * OH Account 검증용 name_en → code 맵.
     * level 2, AC0052 제외, nameEn이 있는 계정만. 엑셀 영문명으로 코드 조회 시 사용.
     */
    private Map<String, String> buildOhAccountNameEnToCodeMap(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        String excludeCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureAccount a : list) {
            if (a.getLevel() != null && a.getLevel() == 2 && !excludeCode.equals(a.getCode())
                    && a.getNameEn() != null && !a.getNameEn().isBlank()) {
                map.put(a.getNameEn().trim().toLowerCase(), a.getCode());
            }
        }
        return map;
    }

    /**
     * Potential Account2 검증용 Measure Account lookup 맵(name_en → MeasureAccount).
     */
    private Map<String, MeasureAccount> buildAccountByNameEnMap(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        Map<String, MeasureAccount> map = new LinkedHashMap<>();
        for (MeasureAccount a : list) {
            if (a.getNameEn() != null && !a.getNameEn().isBlank()) {
                map.put(a.getNameEn().trim().toLowerCase(), a);
            }
        }
        return map;
    }

    /**
     * Module 컬럼 검증: 이름으로 모듈 존재 여부 + staffing 전원 지정 여부.
     * <ul>
     *   <li>Module 셀 비어 있으면 검사 생략(통과).</li>
     *   <li>값이 있으면: 해당 사업에 동일 이름(대소문자 무시) 모듈이 있는지 조회 → 없으면 MODULE_NOT_FOUND.</li>
     *   <li>모듈이 있으면: PMO·Module Leader·Module Controller·Board Coach 전원 지정 여부 확인 → 미비 시 MODULE_STAFFING_INCOMPLETE.</li>
     * </ul>
     *
     * @return 검증 통과 시 true, 실패 시 notApplied 추가 후 false
     */
    private boolean isModuleValid(MeasureUploadRowDto measureRow, int rowNum,
                                  Map<String, NodeModule> moduleByName,
                                  List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String moduleName = cell(measureRow, MassUploadHeader.MODULE);
        if (moduleName == null || moduleName.isBlank()) {
            return true;
        }
        String key = moduleName.trim().toLowerCase();
        NodeModule module = moduleByName != null ? moduleByName.get(key) : null;
        if (module == null) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MODULE, MassUploadErrorCode.MODULE_NOT_FOUND, moduleName.trim(), rowTrackingId, rowMappingCode));
            return false;
        }
        if (!isModuleStaffingComplete(module)) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MODULE, MassUploadErrorCode.MODULE_STAFFING_INCOMPLETE, moduleName.trim(), rowTrackingId, rowMappingCode));
            return false;
        }
        return true;
    }

    /**
     * 기존 Measure(Measure ID 있음)에 대해 DB Potential과 시트 Potential의 Account2 의미 중복을 notApplied로 추가.
     */
    private void addNotAppliedForPotentialAccount2DuplicateWithDb(String key,
                                                                  MeasureTaskPotentialDto dto,
                                                                  NodeMeasure measure,
                                                                  Map<String, MeasureAccount> accountByNameEn,
                                                                  Set<String> potentialYearOutKeyRows,
                                                                  Set<String> potentialAccount2DuplicateKeyRows,
                                                                  Set<String> potentialAccount2DuplicateWithDbKeyRows,
                                                                  List<MassUploadNotAppliedItemDto> notAppliedItems) {
        if (dto == null || dto.getPotentialRows() == null || dto.getPotentialRows().isEmpty()) {
            return;
        }
        Set<String> existingSemanticKeys = buildExistingPotentialSemanticKeys(measure);
        if (existingSemanticKeys.isEmpty()) {
            return;
        }
        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            String keyRow = key + "|" + row.getRowNumber();
            // 이미 다른 이유(연도 기간 밖, 시트 내 Account2 중복)로 제외된 행은 스킵
            if (potentialYearOutKeyRows.contains(keyRow)
                    || potentialAccount2DuplicateKeyRows.contains(keyRow)) {
                continue;
            }
            String account2 = cellPotential(row, MassUploadHeader.ACCOUNT2);
            String semanticKey = buildSemanticKeyForSheetAccount2(account2, accountByNameEn);
            if (semanticKey == null) {
                continue;
            }
            if (existingSemanticKeys.contains(semanticKey)) {
                potentialAccount2DuplicateWithDbKeyRows.add(keyRow);
                notAppliedItems.add(notApplied(
                        MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                        row.getRowNumber(),
                        MassUploadHeader.ACCOUNT2,
                        MassUploadErrorCode.POTENTIAL_ACCOUNT2_DUPLICATE_WITH_DB,
                        account2
                ));
            }
        }
    }

    /**
     * 기존 Measure의 활성 Potential 목록으로부터 Account2 의미 키(Set)를 구성.
     */
    private Set<String> buildExistingPotentialSemanticKeys(NodeMeasure measure) {
        if (measure == null || measure.getId() == null) {
            return Set.of();
        }
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(measure.getId());
        if (potentials == null || potentials.isEmpty()) {
            return Set.of();
        }
        Set<String> keys = new HashSet<>();
        for (MeasurePotential p : potentials) {
            String accountCode = p.getMeasureAccountCode();
            String accountName = p.getMeasureAccountName();
            String semanticKey = buildSemanticKeyForDbAccount(accountCode, accountName);
            if (semanticKey != null) {
                keys.add(semanticKey);
            }
        }
        return keys;
    }

    /**
     * DB Potential의 account_code/account_name으로부터 Account2 의미 키 생성.
     */
    private String buildSemanticKeyForDbAccount(String accountCode, String accountName) {
        if (accountCode == null || accountCode.isBlank()) {
            return null;
        }
        if (isOthersKpisCode(accountCode)) {
            if (accountName == null || accountName.isBlank()) {
                return null;
            }
            return "OTHERS:" + accountName.trim().toLowerCase();
        }
        return "NORMAL:" + accountCode.trim();
    }

    /**
     * 시트 Account2 텍스트와 Measure Account lookup으로부터 Account2 의미 키 생성.
     */
    private String buildSemanticKeyForSheetAccount2(String account2, Map<String, MeasureAccount> accountByNameEn) {
        if (account2 == null || account2.isBlank() || accountByNameEn == null) {
            return null;
        }
        String normalizedText = account2.trim().toLowerCase();
        MeasureAccount account = accountByNameEn.get(normalizedText);
        if (account == null || account.getCode() == null || account.getCode().isBlank()) {
            return null;
        }
        String code = account.getCode().trim();
        if (isOthersKpisCode(code)) {
            return "OTHERS:" + normalizedText;
        }
        return "NORMAL:" + code;
    }

    private boolean isOthersKpisCode(String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        String trimmed = code.trim();
        return MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode().equals(trimmed)
                || MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode().equals(trimmed);
    }

    /**
     * Module staffing 전원 지정 여부.
     * PMO, Module Leader, Module Controller, Board Coach 네 역할이 모두 non-null이어야 true.
     */
    private static boolean isModuleStaffingComplete(NodeModule module) {
        return module != null
                && module.getPmoId() != null
                && module.getModuleLeaderId() != null
                && module.getModuleControllerId() != null
                && module.getBoardCoachId() != null;
    }

    /**
     * 사업별 Module 이름 → NodeModule 맵 생성.
     * NodeTreeQueryPort로 해당 사업의 활성·비tmp 모듈 목록을 조회한 뒤,
     * 모듈 이름(trim 후 소문자)을 키로 하는 맵을 만든다. Module 컬럼 값으로 이름 검색 시 사용.
     */
    private Map<String, NodeModule> buildModuleByNameMap(Long nodeBusinessId) {
        if (nodeBusinessId == null) {
            return Map.of();
        }
        List<NodeModule> list = nodeTreeQueryPort.findModulesByBusinessId(nodeBusinessId);
        Map<String, NodeModule> map = new LinkedHashMap<>();
        for (NodeModule m : list) {
            if (m.getName() != null && !m.getName().isBlank()) {
                map.put(m.getName().trim().toLowerCase(), m);
            }
        }
        return map;
    }

    /**
     * 기존 Measure(Measure ID 있음)에 대해 시트의 Measure Level이 현재 DB 레벨보다 낮으면 notApplied.
     * Measure Level 셀이 비어 있으면 검사하지 않음.
     */
    private boolean isMeasureLevelDownAllowed(MeasureUploadRowDto measureRow, int rowNum, NodeMeasure measure,
                                              List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
        if (levelCell == null || levelCell.isBlank()) {
            return true;
        }
        MeasureLevelCode requested = parseMeasureLevelCode(levelCell);
        if (requested == null) {
            return true;
        }
        String currentCode = measure.getMeasureLevelCode();
        if (currentCode == null || currentCode.isBlank()) {
            return true;
        }
        try {
            MeasureLevelCode current = MeasureLevelCode.fromCode(currentCode);
            if (requested.ordinal() < current.ordinal()) {
                notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                        MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_DOWN_NOT_ALLOWED, levelCell, rowTrackingId, rowMappingCode));
                return false;
            }
        } catch (Exception e) {
            return true;
        }
        return true;
    }

    /** Measure Level 셀 파싱. "00","01" 또는 "IL0","IL1" 등 지원. */
    private static MeasureLevelCode parseMeasureLevelCode(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String v = raw.trim();
        try {
            return MeasureLevelCode.fromCode(v);
        } catch (Exception e) {
            try {
                return MeasureLevelCode.valueOf(v);
            } catch (Exception e2) {
                return null;
            }
        }
    }

    /**
     * 기존 Measure에 대해 시트의 Implementation Level이 DB 레벨보다 높으면(레벨 상승 요청),
     * 해당 레벨 필수값이 행·Task·Potential에 있는지 검사. 없으면 notApplied.
     * <p>IL1 = Measure 행: Name, Type, Legal Entity, Cost Center, Start/End Year, Measure Owner.</p>
     * <p>IL2 = IL1 + Measure Description + (Task 1개 이상 + Potential 1개 이상). Task/Potential은 엑셀 시트 또는 DB 중 하나만 있어도 충족.</p>
     */
    private boolean isMeasureLevelUpAllowed(MeasureUploadRowDto measureRow, int rowNum, NodeMeasure measure,
                                            MeasureTaskPotentialDto dto, List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
        if (levelCell == null || levelCell.isBlank()) {
            return true;
        }
        MeasureLevelCode requested = parseMeasureLevelCode(levelCell);
        if (requested == null) {
            return true;
        }
        String currentCode = measure.getMeasureLevelCode();
        if (currentCode == null || currentCode.isBlank()) {
            return true;
        }
        MeasureLevelCode current;
        try {
            current = MeasureLevelCode.fromCode(currentCode);
        } catch (Exception e) {
            return true;
        }
        if (requested.ordinal() <= current.ordinal()) {
            return true;
        }
        if (!hasRequiredMeasureRowFieldsForLevel(measureRow, requested)) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_UP_REQUIRED_DATA_MISSING, levelCell, rowTrackingId, rowMappingCode));
            return false;
        }
        if (requested.ordinal() >= MeasureLevelCode.IL2.ordinal()) {
            boolean hasTask = hasTaskInSheetOrDb(dto, measure.getId());
            boolean hasPotential = hasPotentialInSheetOrDb(dto, measure.getId());
            if (!hasTask || !hasPotential) {
                notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                        MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_UP_REQUIRED_DATA_MISSING, levelCell, rowTrackingId, rowMappingCode));
                return false;
            }
        }
        return true;
    }

    /**
     * 신규 행(Measure ID 없음): Implementation Level이 IL2 이상이면 시트 기준으로만 필수 검사.
     * (DB에 Measure가 없으므로 시트에 Task 1개·Potential 1개가 있어야 함.)
     */
    private boolean isNewRowLevelRequirementMet(MeasureUploadRowDto measureRow, int rowNum, MeasureTaskPotentialDto dto,
                                               List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
        if (levelCell == null || levelCell.isBlank()) {
            return true;
        }
        MeasureLevelCode requested = parseMeasureLevelCode(levelCell);
        if (requested == null || requested.ordinal() < MeasureLevelCode.IL2.ordinal()) {
            return true;
        }
        if (!hasRequiredMeasureRowFieldsForLevel(measureRow, requested)) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_UP_REQUIRED_DATA_MISSING, levelCell, rowTrackingId, rowMappingCode));
            return false;
        }
        boolean hasTaskInSheet = dto != null && dto.getTaskRows() != null && !dto.getTaskRows().isEmpty();
        boolean hasPotentialInSheet = dto != null && dto.getPotentialRows() != null && !dto.getPotentialRows().isEmpty();
        if (!hasTaskInSheet || !hasPotentialInSheet) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_UP_REQUIRED_DATA_MISSING, levelCell, rowTrackingId, rowMappingCode));
            return false;
        }
        return true;
    }

    /**
     * 기존 Measure가 IL1일 때 Task/Potential 시트에 Act/FC 데이터가 있으면 notApplied.
     * @return true면 notApplied 추가됐으므로 caller는 continue
     */
    private boolean isIl1AndHasActFcData(String measureLevelCode, MeasureTaskPotentialDto dto, String sheet, int rowNum,
                                         List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        if (!MeasureLevelCode.IL1.getCode().equals(measureLevelCode)) {
            return false;
        }
        if (taskRowsContainActFcData(dto) || potentialRowsContainActFcData(dto)) {
            notAppliedItems.add(notApplied(sheet, rowNum, MassUploadHeader.MEASURE_LEVEL,
                    MassUploadErrorCode.MEASURE_IL1_ACT_FC_NOT_ALLOWED, measureLevelCode, rowTrackingId, rowMappingCode));
            return true;
        }
        return false;
    }

    /** DB에 등록된 Measure가 이미 IL3 또는 IL4이면 Mass Upload로 수정 불가 → notApplied. */
    private boolean isDbMeasureIl3OrIl4(NodeMeasure measure, int rowNum,
                                         List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCode = measure.getMeasureLevelCode();
        if (levelCode == null || levelCode.isBlank()) {
            return false;
        }
        if (MeasureLevelCode.IL3.getCode().equals(levelCode) || MeasureLevelCode.IL4.getCode().equals(levelCode)) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_LEVEL_IL3_IL4_NOT_ALLOWED, levelCode, rowTrackingId, rowMappingCode));
            return true;
        }
        return false;
    }

    /** IL0일 때 시트의 Status는 Not Started만 허용. 비어 있으면 통과. */
    private static final String STATUS_NOT_STARTED = "Not Started";

    private boolean isIl0StatusAllowed(MeasureUploadRowDto measureRow, int rowNum, boolean isIl0,
                                       List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        if (!isIl0) {
            return true;
        }
        String statusCell = cell(measureRow, MassUploadHeader.MEASURE_STATUS);
        if (statusCell == null || statusCell.isBlank()) {
            return true;
        }
        if (statusCell.trim().equalsIgnoreCase(STATUS_NOT_STARTED)) {
            return true;
        }
        notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                MassUploadHeader.MEASURE_STATUS, MassUploadErrorCode.MEASURE_IL0_STATUS_MUST_BE_NOT_STARTED, statusCell.trim(), rowTrackingId, rowMappingCode));
        return false;
    }

    /** 시트의 Implementation Level이 IL3 또는 IL4이면 Mass Upload 불가 → notApplied. */
    private boolean isIl3OrIl4Requested(MeasureUploadRowDto measureRow, int rowNum,
                                        List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
        if (levelCell == null || levelCell.isBlank()) {
            return false;
        }
        MeasureLevelCode level = parseMeasureLevelCode(levelCell);
        if (level == MeasureLevelCode.IL3 || level == MeasureLevelCode.IL4) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_IL3_IL4_NOT_ALLOWED, levelCell, rowTrackingId, rowMappingCode));
            return true;
        }
        return false;
    }

    /** 신규 행이 Implementation Level = IL1인데 Task/Potential에 Act/FC 데이터가 있으면 notApplied. */
    private boolean isIl1AndHasActFcDataForNewRow(MeasureUploadRowDto measureRow, MeasureTaskPotentialDto dto, int rowNum,
                                                  List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
        MeasureLevelCode level = parseMeasureLevelCode(levelCell);
        if (level != MeasureLevelCode.IL1) {
            return false;
        }
        return isIl1AndHasActFcData(MeasureLevelCode.IL1.getCode(), dto, MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, notAppliedItems, rowTrackingId, rowMappingCode);
    }

    /** Task 시트 행 중 Act/FC 컬럼(헤더에 "(Act/FC)" 포함 또는 "Start"/"End")에 값이 있는지. */
    private static boolean taskRowsContainActFcData(MeasureTaskPotentialDto dto) {
        if (dto == null || dto.getTaskRows() == null) {
            return false;
        }
        for (TaskUploadRowDto row : dto.getTaskRows()) {
            if (row.getCells() == null) {
                continue;
            }
            for (Map.Entry<String, String> e : row.getCells().entrySet()) {
                String key = e.getKey() != null ? e.getKey().trim().toLowerCase() : "";
                String val = e.getValue();
                if (val == null || val.isBlank()) {
                    continue;
                }
                if (key.contains("(act/fc)") || "start".equals(key) || "end".equals(key)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Potential 시트 행 중 Plan이 아닌 컬럼(연도/월 등)에 값이 있는지. Act/FC 금액으로 간주. */
    private static boolean potentialRowsContainActFcData(MeasureTaskPotentialDto dto) {
        if (dto == null || dto.getPotentialRows() == null) {
            return false;
        }
        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            if (row.getCells() == null) {
                continue;
            }
            for (Map.Entry<String, String> e : row.getCells().entrySet()) {
                String key = e.getKey() != null ? e.getKey().trim() : "";
                String val = e.getValue();
                if (val == null || val.isBlank()) {
                    continue;
                }
                if (key.toLowerCase().contains("(plan)")) {
                    continue;
                }
                if (key.length() == 4 && key.matches("\\d{4}")) {
                    return true;
                }
                if (key.length() >= 6 && key.substring(0, 6).matches("\\d{6}")) {
                    return true;
                }
            }
        }
        return false;
    }

    /** 엑셀 시트에 Task 행이 1개 이상 있거나, DB에 해당 Measure의 활성 Task가 1개 이상 있으면 true. */
    private boolean hasTaskInSheetOrDb(MeasureTaskPotentialDto dto, Long nodeMeasureId) {
        if (dto != null && dto.getTaskRows() != null && !dto.getTaskRows().isEmpty()) {
            return true;
        }
        if (nodeMeasureId != null && measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId) != null) {
            return !measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId).isEmpty();
        }
        return false;
    }

    /** 엑셀 시트에 Potential 행이 1개 이상 있거나, DB에 해당 Measure의 활성 Potential이 1개 이상 있으면 true. */
    private boolean hasPotentialInSheetOrDb(MeasureTaskPotentialDto dto, Long nodeMeasureId) {
        if (dto != null && dto.getPotentialRows() != null && !dto.getPotentialRows().isEmpty()) {
            return true;
        }
        if (nodeMeasureId != null && measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId) != null) {
            return !measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId).isEmpty();
        }
        return false;
    }

    /** 요청 레벨(IL1 이상)에 필요한 Measure 행 필드만 검사. IL1=기본 필드. IL2+=기본+Description. (Task/Potential은 별도 검사) */
    private static boolean hasRequiredMeasureRowFieldsForLevel(MeasureUploadRowDto row, MeasureLevelCode requestedLevel) {
        if (row == null || requestedLevel == null) {
            return false;
        }
        if (requestedLevel == MeasureLevelCode.IL0) {
            return true;
        }
        boolean hasName = isCellPresent(row, MassUploadHeader.MEASURE_NAME);
        boolean hasType = isCellPresent(row, MassUploadHeader.MEASURE_TYPE);
        boolean hasLegal = isCellPresent(row, MassUploadHeader.LEGAL_ENTITY);
        boolean hasCost = (cellCostCenterOrDepartment(row) != null);
        boolean hasStart = isCellPresent(row, MassUploadHeader.START_YEAR);
        boolean hasEnd = isCellPresent(row, MassUploadHeader.END_YEAR);
        boolean hasOwner = isCellPresent(row, MassUploadHeader.MEASURE_OWNER);
        if (!hasName || !hasType || !hasLegal || !hasCost || !hasStart || !hasEnd || !hasOwner) {
            return false;
        }
        if (requestedLevel.ordinal() >= MeasureLevelCode.IL2.ordinal()) {
            return isCellPresent(row, MassUploadHeader.DESCRIPTION);
        }
        return true;
    }

    private static boolean isCellPresent(MeasureUploadRowDto row, String col) {
        String v = cell(row, col);
        return v != null && !v.isBlank();
    }

    /**
     * OH Account 셀 값 검증.
     * 비어 있으면 통과. 값이 있으면 코드 그대로 또는 name_en으로 조회한 코드가 유효 목록(level 2, AC0052 제외)에 있는지 확인.
     * 무효 시 notApplied 추가 후 false 반환.
     */
    private boolean isOhAccountValid(MeasureUploadRowDto measureRow,
                                     Set<String> ohAccountValidCodes,
                                     Map<String, String> ohAccountNameEnToCode,
                                     List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String value = cell(measureRow, MassUploadHeader.OH_ACCOUNT);
        if (value == null || value.isBlank()) {
            return true;
        }
        String trimmed = value.trim();
        if (ohAccountValidCodes.contains(trimmed)) {
            return true;
        }
        String codeByName = ohAccountNameEnToCode.get(trimmed.toLowerCase());
        if (codeByName != null && ohAccountValidCodes.contains(codeByName)) {
            return true;
        }
        notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, measureRow.getRowNumber(),
                MassUploadHeader.OH_ACCOUNT, MassUploadErrorCode.OH_ACCOUNT_INVALID, value, rowTrackingId, rowMappingCode));
        return false;
    }

    /** Measure 행에서 헤더명(col)에 해당하는 셀 값 반환. 없거나 공백이면 null. */
    private static String cell(MeasureUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /** Measure 행에서 Cost Center 또는 Department 컬럼 값 반환 (둘 중 하나만 있어야 함). */
    private static String cellCostCenterOrDepartment(MeasureUploadRowDto row) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        return MassUploadCellUtil.getCellValueByHeaderFirstOf(row.getCells(), MassUploadHeader.COST_CENTER, MassUploadHeader.DEPARTMENT);
    }

    /** Task 행에서 헤더명(col)에 해당하는 셀 값 반환. 없거나 공백이면 null. */
    private static String cellTask(TaskUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /** Potential 행에서 헤더명(col)에 해당하는 셀 값 반환. 없거나 공백이면 null. */
    private static String cellPotential(PotentialUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /**
     * 연도 문자열 파싱. "2026" 또는 "Y2026" 형식 지원 (Y 접두어 제거 후 4자리 숫자 사용).
     * 1900~2100 범위만 유효. Measure 기간·Potential 컬럼명 연도 추출에도 사용.
     */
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

    /** notApplied 항목 생성. 시트·행·필드·에러코드·입력값을 담아 반환. Measure Upload 시트일 때 trackingId/mappingCode 넣으면 응답에 포함. */
    private static MassUploadNotAppliedItemDto notApplied(String sheet, Integer row, String field, MassUploadErrorCode errorCode, String value) {
        return notApplied(sheet, row, field, errorCode, value, null, null);
    }

    private static MassUploadNotAppliedItemDto notApplied(String sheet, Integer row, String field, MassUploadErrorCode errorCode, String value,
                                                           String trackingId, String mappingCode) {
        return MassUploadNotAppliedItemDto.builder()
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
