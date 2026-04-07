package com.lge.winx.biz.measure.massupload.application.validate;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto;
import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadErrorCode;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.massupload.application.code.MassUploadInputCodeResolver;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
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
 *   <li><b>기존 Measure(Measure ID 있음):</b> Implementation Level 셀 필수. DB의 measure_level_code와 동일해야 함. 다르면 notApplied(상·하향 모두 불가).</li>
 *   <li><b>신규 Measure(Measure ID 없음):</b> 시트에 지정한 레벨에 대해 필수 필드·Task·Potential 조건은 기존과 같이 검증.</li>
 *   <li>IL1 단계: Task는 Plan 컬럼만·Act/FC·Issues &amp; Remarks 금지, 필수 컬럼 검증(§3.8.2). Potential은 Plan 외 금지.</li>
 *   <li>IL2 단계: Task는 Issues &amp; Remarks 제외 필수 컬럼 검증(No·Action·Plan·Act/FC·Task Status — §3.8.2).</li>
 *   <li>IL3, IL4는 Mass Upload에서 입력·수정 불가. 시트에 IL3/IL4 입력 시 notApplied. DB가 이미 IL3/IL4인 Measure도 수정 불가(notApplied).</li>
 *   <li>IL0 단계에서는 시트의 Status가 필수이며 Not Started만 허용. 빈 칸·다른 값(Started, Completed 등) 입력 시 notApplied.</li>
 *   <li>IL1·IL2 단계에서는 시트의 Status가 필수이며 Started 또는 Dropped만 허용. 빈 칸·Not Started·Completed 등은 notApplied.</li>
 *   <li>§3.5 `필`·IL0 `×` 컬럼·IL0 Task/Potential 행 금지는 전용 검증 메서드로 처리한다.</li>
 * </ol>
 * <p><b>레벨 필수 조건 판단:</b> 신규 등록은 시트로만 판단. 기존 Measure는 레벨 변경이 없으므로 “상향 시 필수값” 교차 검증은 하지 않는다.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MassUploadValidationService {

    /** IL0(§3.5 `×`) — 값이 있으면 안 되는 Measure Upload 컬럼 */
    private static final String[] IL0_FORBIDDEN_MEASURE_HEADERS = {
            MassUploadHeader.FREQUENCY,
            MassUploadHeader.OH_ACCOUNT,
            MassUploadHeader.CUSTOMIZED,
            MassUploadHeader.ASSUMPTION,
            MassUploadHeader.DESCRIPTION,
    };

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final NodeTreeQueryPort nodeTreeQueryPort;
    private final MassUploadInputCodeResolver massUploadInputCodeResolver;
    private final CandidateQueryUseCase candidateQueryUseCase;

    /**
     * 파싱·Map 구성 결과를 검증하여 적용 가능/불가 목록을 반환한다.
     *
     * @param nodeBusinessId 사업 ID (Measure 소속·Module·OH Account 조회에 사용)
     * @param map            MapBuilder 결과. 키=Measure ID 또는 Mapping code, 값=해당 Measure 행 + Task/Potential 행 목록
     * @param parseResult    파싱 결과 (중복 검사는 시트 원본 행 번호 기준)
     * @return appliedItems(적용 대상), notAppliedItems(오류·제외 대상).
     */
    public MassUploadValidationResult validate(Long nodeBusinessId,
                                                Map<String, MeasureTaskPotentialDto> map,
                                                MassUploadParseResult parseResult) {
        MassUploadValidationCollector out = new MassUploadValidationCollector();

        // 입력 Map이 비어 있으면 검증할 대상이 없으므로 빈 결과를 반환한다.
        if (map == null || map.isEmpty()) {
            return MassUploadValidationResult.builder()
                    .appliedItems(out.getAppliedItems())
                    .notAppliedItems(out.getNotAppliedItems())
                    .build();
        }

        MassUploadValidationContext ctx = buildValidationContext(nodeBusinessId, map, parseResult, out);

        // 신규 Measure 이름 중복 감지용: 이번 업로드에서 이미 처리한 (initiativeId|measureName) 추적
        Set<String> seenNewMeasureNameKeys = new HashSet<>();

        // ======================================================================
        // 2) "키(Measure 기준)" 교차 시트/DB 정합성 검증
        // - Potential 통화 단일화는 시트 단독 검증, DB와의 통화는 2b 루프 선행 검증
        // ======================================================================

        // ----- 2b) 키별 검증: Measure 존재·소속, OH Account, Module, applied/notApplied 판단 -----
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            MeasureTaskPotentialDto dto = entry.getValue();
            validatePotentialCurrencyAgainstDb(key, dto, ctx, out, nodeBusinessId);
            MeasureUploadRowDto measureRow = dto.getMeasureRow();

            if (measureRow == null) {
                // Measure 시트에 해당 키 행 없음: 기등록 tracking_id면 Task/Potential만 검증·적용 허용
                validateOrphanTaskPotentialGroupForExistingMeasure(key, dto, nodeBusinessId, ctx, out);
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
            if (hasMeasureId && ctx.duplicateMeasureIds.contains(measureId.trim())) {
                continue;
            }
            if (out.isNotAppliedRow(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum)) {
                continue;
            }
            if (!isImplementationLevelPresentAndValid(measureRow, rowNum, out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                continue;
            }
            if (isIl3OrIl4Requested(measureRow, rowNum, out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                continue;
            }
            MeasureLevelCode sheetLevel = parseMeasureLevelCode(cell(measureRow, MassUploadHeader.MEASURE_LEVEL));
            if (MeasureLevelCode.IL0.equals(sheetLevel)) {
                if (!validateIl0MeasureForbiddenColumnsEmpty(measureRow, rowNum, out, rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!validateIl0MeasureHasNoTaskOrPotentialRows(dto, rowNum, out, rowTrackingId, rowMappingCode, hasMeasureId)) {
                    continue;
                }
            }
            if (!validateMeasureSheetRequiredFieldsByLevel(sheetLevel, measureRow, rowNum, out, rowTrackingId, rowMappingCode)) {
                continue;
            }
            if (!isDepartmentValid(measureRow, rowNum, ctx.departmentNameToCode, out, rowTrackingId, rowMappingCode)) {
                continue;
            }
            if (!isMeasureTypeValid(measureRow, rowNum, ctx.measureTypeNameToCode, out, rowTrackingId, rowMappingCode)) {
                continue;
            }
            if (!isLegalEntityValid(measureRow, rowNum, ctx.legalEntityNameToCode, out, rowTrackingId, rowMappingCode)) {
                continue;
            }
            if (!isFrequencyValid(measureRow, rowNum, ctx.frequencyNameToCode, out, rowTrackingId, rowMappingCode)) {
                continue;
            }
            if (!isCustomizedValid(measureRow, rowNum, ctx.customizedNameToCode, out, rowTrackingId, rowMappingCode)) {
                continue;
            }

            if (hasMeasureId) {
                // ----- 기존 Measure 수정 흐름(Measure ID 있음) -----
                // DB 존재/소속/IL3·IL4 제한/시트 레벨=DB 등을 모두 통과해야 applied로 인정한다.
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingId(measureId.trim());
                if (measureOpt.isEmpty()) {
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_ID_NOT_FOUND, measureId, rowTrackingId, rowMappingCode));
                    continue;
                }
                if (!nodeBusinessId.equals(measureOpt.get().getNodeBusinessId())) {
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_ID_BUSINESS_MISMATCH, measureId, rowTrackingId, rowMappingCode));
                    continue;
                }
                if (isDbMeasureIl3OrIl4(measureOpt.get(), rowNum, out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isMeasureLevelUnchangedForExistingMeasure(measureRow, rowNum, measureOpt.get(), out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isOhAccountValid(measureRow, ctx.ohAccountValidCodes, ctx.ohAccountNameEnToCode, out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isModuleValid(nodeBusinessId, measureRow, rowNum, ctx.moduleByName, out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isExistingMeasureSheetPathMatchesDbInitiative(measureRow, rowNum, measureOpt.get(),
                        ctx.initiativePathToId, out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                    continue;
                }
                // 시트 Implementation Level 기준 Task/Potential 규칙 (IL1 Plan-only Task, IL2 Task 필수 등 — §3.8.2)
                String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
                MeasureLevelCode requestedLevel = parseMeasureLevelCode(levelCell);
                String effectiveLevelCode = requestedLevel != null ? requestedLevel.getCode() : null;
                if (MeasureLevelCode.IL1.getCode().equals(effectiveLevelCode)) {
                    if (!validateIl1TaskRows(dto, out)) {
                        addMeasureRowNotAppliedDueToTaskIfNeeded(measureRow, out, rowTrackingId, rowMappingCode);
                        continue;
                    }
                    if (potentialRowsContainActFcData(dto)) {
                        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_LEVEL,
                                MassUploadErrorCode.MEASURE_IL1_ACT_FC_NOT_ALLOWED, effectiveLevelCode, rowTrackingId, rowMappingCode));
                        continue;
                    }
                } else if (MeasureLevelCode.IL2.getCode().equals(effectiveLevelCode)) {
                    if (!validateIl2TaskRows(dto, out)) {
                        addMeasureRowNotAppliedDueToTaskIfNeeded(measureRow, out, rowTrackingId, rowMappingCode);
                        continue;
                    }
                }
                if (!isIl0StatusAllowed(measureRow, rowNum, MeasureLevelCode.IL0.getCode().equals(measureOpt.get().getMeasureLevelCode()), out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                    continue;
                }
                if (!isIl1OrIl2StatusAllowed(measureRow, rowNum, isIl1OrIl2LevelCode(measureOpt.get().getMeasureLevelCode()), out.getNotAppliedItems(), rowTrackingId, rowMappingCode)) {
                    continue;
                }
                // Measure 자체가 applied이면, 하위 Task/Potential도 "개별 제외 사유"가 없는 행에 한해 applied로 포함한다.
                out.addApplied(MassUploadAppliedItemDto.builder()
                        .sheet(MassUploadExcelParser.SHEET_MEASURE_UPLOAD)
                        .row(rowNum)
                        .mappingCode(hasMappingCode ? mappingCode.trim() : null)
                        .trackingId(measureId.trim())
                        .build());
                addAppliedForTaskPotentialRows(dto, key, measureId.trim(), out,
                        ctx.taskDuplicateKeyRows,
                        ctx.potentialYearOutKeyRows,
                        ctx.potentialAccount2DuplicateKeyRows);
            } else {
                // ----- 신규 Measure 생성 흐름(Measure ID 없음) -----
                // 신규는 DB 기준 검증이 불가하므로 "시트 자체 완결성(필수값/레벨 필수조건)"으로만 판단한다.
                // 신규 행: mappingCode 필수 (스펙 1-3). 레벨은 엑셀 시트로만 판단(DB 없음).
                if (!hasMappingCode) {
                    out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MAPPING_CODE, MassUploadErrorCode.MAPPING_CODE_REQUIRED_FOR_NEW_ROW, null, null, null));
                    continue;
                }
                if (!isOhAccountValid(measureRow, ctx.ohAccountValidCodes, ctx.ohAccountNameEnToCode, out.getNotAppliedItems(), null, rowMappingCode)) {
                    continue;
                }
                if (!isModuleValid(nodeBusinessId, measureRow, rowNum, ctx.moduleByName, out.getNotAppliedItems(), null, rowMappingCode)) {
                    continue;
                }
                if (!isNewRowLevelRequirementMet(measureRow, rowNum, dto, out.getNotAppliedItems(), null, rowMappingCode)) {
                    continue;
                }
                MeasureLevelCode newRowLevel = parseMeasureLevelCode(cell(measureRow, MassUploadHeader.MEASURE_LEVEL));
                if (MeasureLevelCode.IL1.equals(newRowLevel)) {
                    if (!validateIl1TaskRows(dto, out)) {
                        addMeasureRowNotAppliedDueToTaskIfNeeded(measureRow, out, null, rowMappingCode);
                        continue;
                    }
                    if (potentialRowsContainActFcData(dto)) {
                        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_LEVEL,
                                MassUploadErrorCode.MEASURE_IL1_ACT_FC_NOT_ALLOWED, MeasureLevelCode.IL1.getCode(), null, rowMappingCode));
                        continue;
                    }
                } else if (MeasureLevelCode.IL2.equals(newRowLevel)) {
                    if (!validateIl2TaskRows(dto, out)) {
                        addMeasureRowNotAppliedDueToTaskIfNeeded(measureRow, out, null, rowMappingCode);
                        continue;
                    }
                }
                if (!isIl0StatusAllowed(measureRow, rowNum, MeasureLevelCode.IL0.equals(newRowLevel), out.getNotAppliedItems(), null, rowMappingCode)) {
                    continue;
                }
                if (!isIl1OrIl2StatusAllowed(measureRow, rowNum, MeasureLevelCode.IL1.equals(newRowLevel) || MeasureLevelCode.IL2.equals(newRowLevel), out.getNotAppliedItems(), null, rowMappingCode)) {
                    continue;
                }
                if (!isNewMeasureNameAvailable(measureRow, rowNum, ctx.initiativePathToId, seenNewMeasureNameKeys, out.getNotAppliedItems(), null, rowMappingCode)) {
                    continue;
                }
                out.addApplied(MassUploadAppliedItemDto.builder()
                        .sheet(MassUploadExcelParser.SHEET_MEASURE_UPLOAD)
                        .row(rowNum)
                        .mappingCode(mappingCode.trim())
                        .trackingId(null)
                        .build());
                addAppliedForTaskPotentialRows(dto, key, null, out,
                        ctx.taskDuplicateKeyRows,
                        ctx.potentialYearOutKeyRows,
                        ctx.potentialAccount2DuplicateKeyRows);
            }
        }

        // Task/Potential 전용: Measure 시트에 없고 시트에만 있는 키에 대한 notApplied는 위에서 addNotAppliedForTaskPotentialRows 로 처리됨.
        return MassUploadValidationResult.builder()
                .appliedItems(out.getAppliedItems())
                .notAppliedItems(out.getNotAppliedItems())
                .build();
    }

    /**
     * {@link #loadValidationLookupCaches} → {@link #runSheetOnlyValidation} 순으로 수행한 뒤
     * 교차 검증용 {@link MassUploadValidationContext}를 만든다.
     */
    private MassUploadValidationContext buildValidationContext(Long nodeBusinessId,
                                                               Map<String, MeasureTaskPotentialDto> map,
                                                               MassUploadParseResult parseResult,
                                                               MassUploadValidationCollector out) {
        // Phase 0: 검증에 등장하는 tracking_id 일괄 조회 (시트 연도·교차 검증에서 N+1 방지)
        Set<String> trackingIdsForBatch = collectTrackingIdsForBatchLoad(map, parseResult);
        Map<String, NodeMeasure> measuresByTrackingId =
                massUploadMeasureQueryPort.findByTrackingIdsInBusiness(trackingIdsForBatch, nodeBusinessId);

        // Phase A: DB·resolver 기준 lookup (교차 검증에서 재사용)
        ValidationLookupCaches lookups = loadValidationLookupCaches(nodeBusinessId);
        // Phase B: 시트 단독 규칙 + 키별 통화·기간 스냅샷(notApplied는 out에 이미 반영됨)
        MassUploadSheetOnlyValidator.SheetOnlyOutput sheetOut =
                runSheetOnlyValidation(nodeBusinessId, map, parseResult, out, measuresByTrackingId);

        // Phase C: 신규 Measure 이름 중복 검증용 Initiative 전체 경로(Module|Workstream|Project|Initiative) → ID 맵 (1회 배치 조회)
        // 시트 Module 컬럼까지 포함해야 한다. 동일 사업 내 서로 다른 모듈에 같은 WS/프로젝트/이니셔티브 이름이 있으면
        // Module 없이 키를 만들면 한 이니셔티브로만 매핑되어 타 모듈 행이 잘못된 initiativeId·이름 중복 오탐이 난다.
        List<NodeModule> modulesForPath = nodeTreeQueryPort.findModulesByBusinessId(nodeBusinessId);
        Map<Long, String> moduleNameLowerById = modulesForPath.stream()
                .filter(m -> m.getName() != null && !m.getName().isBlank())
                .collect(Collectors.toMap(NodeModule::getId, m -> m.getName().trim().toLowerCase()));
        List<Long> moduleIdsForPath = modulesForPath.stream().map(NodeModule::getId).toList();
        List<NodeWorkstream> workstreamsForPath = nodeTreeQueryPort.findWorkstreamsByModuleIds(moduleIdsForPath);
        Map<Long, String> workstreamNameById = workstreamsForPath.stream()
                .filter(w -> w.getName() != null)
                .collect(Collectors.toMap(NodeWorkstream::getId, w -> w.getName().trim().toLowerCase()));
        Map<Long, Long> workstreamIdToModuleId = workstreamsForPath.stream()
                .collect(Collectors.toMap(NodeWorkstream::getId, NodeWorkstream::getNodeModuleId));
        List<Long> workstreamIdsForPath = workstreamsForPath.stream().map(NodeWorkstream::getId).toList();
        List<NodeProject> projectsForPath = nodeTreeQueryPort.findProjectsByWorkstreamIds(workstreamIdsForPath);
        Map<Long, NodeProject> projectById = projectsForPath.stream()
                .collect(Collectors.toMap(NodeProject::getId, p -> p));

        Map<String, Long> initiativePathToId = new HashMap<>();
        for (NodeInitiative ini : nodeTreeQueryPort.findInitiativesByBusinessId(nodeBusinessId)) {
            if (!Boolean.TRUE.equals(ini.getIsActive())) {
                continue;
            }
            String modName = "";
            String wsName;
            String projName;
            Long workstreamIdForModule = null;
            if (ini.getNodeProjectId() != null) {
                NodeProject proj = projectById.get(ini.getNodeProjectId());
                projName = (proj != null && proj.getName() != null) ? proj.getName().trim().toLowerCase() : "";
                if (proj != null) {
                    workstreamIdForModule = proj.getNodeWorkstreamId();
                    wsName = workstreamNameById.getOrDefault(workstreamIdForModule, "");
                } else {
                    wsName = "";
                }
            } else {
                projName = "";
                workstreamIdForModule = ini.getNodeWorkstreamId();
                wsName = workstreamNameById.getOrDefault(workstreamIdForModule, "");
            }
            if (workstreamIdForModule != null) {
                Long moduleId = workstreamIdToModuleId.get(workstreamIdForModule);
                modName = moduleNameLowerById.getOrDefault(moduleId, "");
            }
            String pathKey = modName + "|" + wsName + "|" + projName + "|" + ini.getName().trim().toLowerCase();
            initiativePathToId.putIfAbsent(pathKey, ini.getId());
        }

        // A 산출(맵/Set) + B 산출(중복·통화·기간 키)을 한 컨텍스트로 묶어 이후 키 루프에서 사용
        return MassUploadValidationContext.builder()
                .measuresByTrackingId(measuresByTrackingId)
                // — lookup (Phase A) —
                .ohAccountValidCodes(lookups.ohAccountValidCodes())
                .ohAccountNameEnToCode(lookups.ohAccountNameEnToCode())
                .moduleByName(lookups.moduleByName())
                .accountByNameEn(lookups.accountByNameEn())
                .departmentNameToCode(lookups.departmentNameToCode())
                .legalEntityNameToCode(lookups.legalEntityNameToCode())
                .measureTypeNameToCode(lookups.measureTypeNameToCode())
                .frequencyNameToCode(lookups.frequencyNameToCode())
                .customizedNameToCode(lookups.customizedNameToCode())
                // — 신규 Measure 이름 중복 검증용 (Phase C) —
                .initiativePathToId(initiativePathToId)
                // — 시트 전용 검증 스냅샷 (Phase B) —
                .duplicateMeasureIds(sheetOut.duplicateMeasureIds())
                .taskDuplicateKeyRows(sheetOut.taskDuplicateKeyRows())
                .potentialAccount2DuplicateKeyRows(sheetOut.potentialAccount2DuplicateKeyRows())
                .potentialYearOutKeyRows(sheetOut.potentialYearOutKeyRows())
                .keyToMeasureCurrency(sheetOut.keyToMeasureCurrency())
                .keyToPotentialCurrencies(sheetOut.keyToPotentialCurrencies())
                .keyToUnifiedPotentialCurrency(sheetOut.keyToUnifiedPotentialCurrency())
                .keyToYearRange(sheetOut.keyToYearRange())
                .build();
    }

    /**
     * 파싱·맵에서 등장하는 Measure ID(tracking) 및 orphan 그룹 키를 모아 1회 IN 조회에 사용한다.
     */
    private Set<String> collectTrackingIdsForBatchLoad(Map<String, MeasureTaskPotentialDto> map,
                                                       MassUploadParseResult parseResult) {
        Set<String> ids = new HashSet<>();
        if (parseResult != null && parseResult.getMeasureRows() != null) {
            for (MeasureUploadRowDto row : parseResult.getMeasureRows()) {
                String mid = cell(row, MassUploadHeader.MEASURE_ID);
                if (mid != null && !mid.isBlank()) {
                    ids.add(mid.trim());
                }
            }
        }
        if (map != null) {
            for (Map.Entry<String, MeasureTaskPotentialDto> e : map.entrySet()) {
                MeasureUploadRowDto mr = e.getValue().getMeasureRow();
                if (mr != null) {
                    String mid = cell(mr, MassUploadHeader.MEASURE_ID);
                    if (mid != null && !mid.isBlank()) {
                        ids.add(mid.trim());
                    }
                } else {
                    String k = e.getKey();
                    if (k != null && !k.isBlank()) {
                        ids.add(k.trim());
                    }
                }
            }
        }
        return ids;
    }

    /**
     * Phase A: 공통 lookup 캐시(성능/일관성).
     * MeasureAccount는 OH Account·Potential Account2 검증에서 공통 사용 → 1회 조회 후 재사용.
     */
    private ValidationLookupCaches loadValidationLookupCaches(Long nodeBusinessId) {
        List<MeasureAccount> activeMeasureAccounts = loadActiveMeasureAccounts(nodeBusinessId);
        return new ValidationLookupCaches(
                buildOhAccountValidCodes(activeMeasureAccounts),
                buildOhAccountNameEnToCodeMap(activeMeasureAccounts),
                buildAccountByNameEnMap(activeMeasureAccounts),
                massUploadInputCodeResolver.getDepartmentNameToCodeMap(),
                massUploadInputCodeResolver.getLegalEntityNameToCodeMap(),
                massUploadInputCodeResolver.getMeasureTypeNameToCodeMap(nodeBusinessId),
                massUploadInputCodeResolver.getFrequencyNameToCodeMap(nodeBusinessId),
                massUploadInputCodeResolver.getCustomizedNameToCodeMap(nodeBusinessId),
                buildModuleByNameMap(nodeBusinessId)
        );
    }

    /**
     * Phase B: 시트 내부 검증 + 통화·기간 사전 수집. 실패 행은 {@code out}에 notApplied로 누적된다.
     */
    private MassUploadSheetOnlyValidator.SheetOnlyOutput runSheetOnlyValidation(Long nodeBusinessId,
                                                                                 Map<String, MeasureTaskPotentialDto> map,
                                                                                 MassUploadParseResult parseResult,
                                                                                 MassUploadValidationCollector out,
                                                                                 Map<String, NodeMeasure> measuresByTrackingId) {
        return new MassUploadSheetOnlyValidator(measuresByTrackingId)
                .validate(nodeBusinessId, map, parseResult, out);
    }

    /**
     * 기존 Measure: Potential 시트 통화(정규화)가 DB {@code node_measure.currency_code}와 다르면 에러.
     */
    private void validatePotentialCurrencyAgainstDb(
            String key,
            MeasureTaskPotentialDto dto,
            MassUploadValidationContext ctx,
            MassUploadValidationCollector out,
            Long nodeBusinessId) {
        String unified = ctx.keyToUnifiedPotentialCurrency.get(key);
        if (unified == null || unified.isBlank()) {
            return;
        }
        List<PotentialUploadRowDto> rows = dto.getPotentialRows();
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Optional<NodeMeasure> measureOpt = Optional.empty();
        MeasureUploadRowDto measureRow = dto.getMeasureRow();
        if (measureRow != null) {
            String mid = cell(measureRow, MassUploadHeader.MEASURE_ID);
            if (mid != null && !mid.isBlank()) {
                measureOpt = massUploadMeasureQueryPort.findByTrackingId(mid.trim());
            }
        } else {
            measureOpt = ctx.findMeasureByTrackingId(key);
        }
        if (measureOpt.isEmpty()) {
            return;
        }
        NodeMeasure m = measureOpt.get();
        if (nodeBusinessId != null && m.getNodeBusinessId() != null && !nodeBusinessId.equals(m.getNodeBusinessId())) {
            return;
        }
        String dbCur = m.getCurrencyCode();
        if (dbCur == null || dbCur.isBlank()) {
            return;
        }
        if (unified.equalsIgnoreCase(dbCur.trim())) {
            return;
        }
        for (PotentialUploadRowDto row : rows) {
            if (out.isNotAppliedRow(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber())) {
                continue;
            }
            out.addNotApplied(notApplied(
                    MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                    row.getRowNumber(),
                    MassUploadHeader.CURRENCY,
                    MassUploadErrorCode.MEASURE_CURRENCY_MISMATCH_WITH_DB,
                    cellPotential(row, MassUploadHeader.CURRENCY)));
        }
    }

    /** Phase A에서만 사용하는 lookup 스냅샷. */
    private record ValidationLookupCaches(
            Set<String> ohAccountValidCodes,
            Map<String, String> ohAccountNameEnToCode,
            Map<String, MeasureAccount> accountByNameEn,
            Map<String, String> departmentNameToCode,
            Map<String, String> legalEntityNameToCode,
            Map<String, String> measureTypeNameToCode,
            Map<String, String> frequencyNameToCode,
            Map<String, String> customizedNameToCode,
            Map<String, NodeModule> moduleByName
    ) {
    }

    /** Measure 검증 통과 시 해당 키의 Task/Potential 행 중 중복·연도기간 실패·Account2 중복 제외하고 applied에 추가 (스펙 2-4, 3-4, 3-5a) */
    private void addAppliedForTaskPotentialRows(MeasureTaskPotentialDto dto, String key, String trackingId,
                                                MassUploadValidationCollector out,
                                                Set<String> taskDuplicateKeyRows,
                                                Set<String> potentialYearOutKeyRows,
                                                Set<String> potentialAccount2DuplicateKeyRows) {
        String tid = trackingId;
        for (var row : dto.getTaskRows()) {
            if (taskDuplicateKeyRows.contains(key + "|" + row.getRowNumber())) {
                continue;
            }
            // Task는 Measure가 applied일 때만 포함되며, 시트 내 중복(trackingId)만 제외한다.
            out.addApplied(MassUploadAppliedItemDto.builder()
                    .sheet(MassUploadExcelParser.SHEET_TASK_UPLOAD)
                    .row(row.getRowNumber())
                    .mappingCode(null)
                    .trackingId(tid)
                    .build());
        }
        for (var row : dto.getPotentialRows()) {
            String keyRow = key + "|" + row.getRowNumber();
            if (potentialYearOutKeyRows.contains(keyRow)
                    || potentialAccount2DuplicateKeyRows.contains(keyRow)) {
                continue;
            }
            // Potential은 기간 밖·시트 내 Account2 중복을 제외한 행만 포함한다. (DB에 동일 계정이 있어도 적용 단계에서 갱신)
            out.addApplied(MassUploadAppliedItemDto.builder()
                    .sheet(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD)
                    .row(row.getRowNumber())
                    .mappingCode(null)
                    .trackingId(tid)
                    .build());
        }
    }

    /**
     * Measure Upload 시트에 해당 키 행이 없고 Task/Potential만 있는 그룹.
     * 그룹 키가 해당 사업의 기등록 {@code tracking_id}일 때만 하위 시트 적용을 허용한다. (Mapping code만 있거나 미등록 ID면 {@link MassUploadErrorCode#MEASURE_NOT_RESOLVED})
     */
    private void validateOrphanTaskPotentialGroupForExistingMeasure(String key, MeasureTaskPotentialDto dto, Long nodeBusinessId,
                                                                    MassUploadValidationContext ctx, MassUploadValidationCollector out) {
        Optional<NodeMeasure> measureOpt = ctx.findMeasureByTrackingId(key);
        if (measureOpt.isEmpty()) {
            addNotAppliedForTaskPotentialRows(dto, out);
            return;
        }
        NodeMeasure dbMeasure = measureOpt.get();
        if (!nodeBusinessId.equals(dbMeasure.getNodeBusinessId())) {
            addNotAppliedTaskPotentialRowsWithMeasureIdError(dto, out, MassUploadErrorCode.MEASURE_ID_BUSINESS_MISMATCH, key, key.trim());
            return;
        }
        if (ctx.duplicateMeasureIds.contains(key.trim())) {
            addNotAppliedTaskPotentialRowsWithMeasureIdError(dto, out, MassUploadErrorCode.MEASURE_ID_DUPLICATE_IN_SHEET, key.trim(), key.trim());
            return;
        }
        boolean hasTasks = dto.getTaskRows() != null && !dto.getTaskRows().isEmpty();
        boolean hasPotentials = dto.getPotentialRows() != null && !dto.getPotentialRows().isEmpty();
        if (!hasTasks && !hasPotentials) {
            return;
        }
        String rowTrackingId = key.trim();
        String levelCodeStr = dbMeasure.getMeasureLevelCode();
        if (levelCodeStr == null || levelCodeStr.isBlank()) {
            addNotAppliedTaskPotentialRowsWithMeasureIdError(dto, out, MassUploadErrorCode.MEASURE_LEVEL_INVALID, levelCodeStr, rowTrackingId);
            return;
        }
        if (MeasureLevelCode.IL3.getCode().equals(levelCodeStr) || MeasureLevelCode.IL4.getCode().equals(levelCodeStr)) {
            addNotAppliedTaskPotentialRowsWithMeasureIdError(dto, out, MassUploadErrorCode.MEASURE_LEVEL_IL3_IL4_NOT_ALLOWED, levelCodeStr, rowTrackingId);
            return;
        }
        MeasureLevelCode dbLevel = parseMeasureLevelCode(levelCodeStr);
        if (dbLevel == null) {
            addNotAppliedTaskPotentialRowsWithMeasureIdError(dto, out, MassUploadErrorCode.MEASURE_LEVEL_INVALID, levelCodeStr, rowTrackingId);
            return;
        }
        if (MeasureLevelCode.IL0.equals(dbLevel)) {
            validateIl0OrphanSubsheetsForbidden(dto, out, rowTrackingId);
            return;
        }
        if (MeasureLevelCode.IL1.equals(dbLevel)) {
            if (!validateIl1TaskRows(dto, out)) {
                return;
            }
            if (potentialRowsContainActFcData(dto)) {
                addNotAppliedPotentialRowsIl1ActFcNotAllowed(dto, out, rowTrackingId);
                return;
            }
        } else if (MeasureLevelCode.IL2.equals(dbLevel)) {
            if (!validateIl2TaskRows(dto, out)) {
                return;
            }
        }
        out.addApplied(MassUploadAppliedItemDto.builder()
                .sheet(MassUploadExcelParser.SHEET_MEASURE_UPLOAD)
                .row(null)
                .mappingCode(null)
                .trackingId(rowTrackingId)
                .build());
        addAppliedForTaskPotentialRows(dto, key, rowTrackingId, out,
                ctx.taskDuplicateKeyRows,
                ctx.potentialYearOutKeyRows,
                ctx.potentialAccount2DuplicateKeyRows);
    }

    private static void addNotAppliedTaskPotentialRowsWithMeasureIdError(MeasureTaskPotentialDto dto, MassUploadValidationCollector out,
                                                                         MassUploadErrorCode code, String value, String rowTrackingId) {
        if (dto.getTaskRows() != null) {
            for (TaskUploadRowDto t : dto.getTaskRows()) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, t.getRowNumber(),
                        MassUploadHeader.MEASURE_ID, code, value, rowTrackingId, null));
            }
        }
        if (dto.getPotentialRows() != null) {
            for (PotentialUploadRowDto p : dto.getPotentialRows()) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, p.getRowNumber(),
                        MassUploadHeader.MEASURE_ID, code, value, rowTrackingId, null));
            }
        }
    }

    /** IL0 Measure: Measure 행 없이 Task/Potential만 온 경우 — 하위 시트 입력 자체가 불가 */
    private static void validateIl0OrphanSubsheetsForbidden(MeasureTaskPotentialDto dto, MassUploadValidationCollector out, String rowTrackingId) {
        if (dto == null) {
            return;
        }
        if (dto.getTaskRows() != null) {
            for (TaskUploadRowDto t : dto.getTaskRows()) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, t.getRowNumber(),
                        MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_IL0_TASK_SHEET_NOT_ALLOWED,
                        null, rowTrackingId, null));
            }
        }
        if (dto.getPotentialRows() != null) {
            for (PotentialUploadRowDto p : dto.getPotentialRows()) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, p.getRowNumber(),
                        MassUploadHeader.MEASURE_ID, MassUploadErrorCode.MEASURE_IL0_POTENTIAL_SHEET_NOT_ALLOWED,
                        null, rowTrackingId, null));
            }
        }
    }

    private static void addNotAppliedPotentialRowsIl1ActFcNotAllowed(MeasureTaskPotentialDto dto, MassUploadValidationCollector out, String rowTrackingId) {
        if (dto.getPotentialRows() == null) {
            return;
        }
        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            if (row == null) {
                continue;
            }
            out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(),
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_IL1_ACT_FC_NOT_ALLOWED,
                    MeasureLevelCode.IL1.getCode(), rowTrackingId, null));
        }
    }

    /** Measure 시트에 해당 키가 없을 때, 그 키에 묶인 Task/Potential 행 전부 MEASURE_NOT_RESOLVED 로 notApplied 추가. */
    private void addNotAppliedForTaskPotentialRows(MeasureTaskPotentialDto dto, MassUploadValidationCollector out) {
        MassUploadErrorCode err = MassUploadErrorCode.MEASURE_NOT_RESOLVED;
        for (var row : dto.getTaskRows()) {
            // Measure 기준 키를 확정할 수 없으므로(Measure 시트 행 없음), Task/Potential은 일괄적으로 notApplied 처리한다.
            out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), MassUploadHeader.MEASURE_ID, err, null));
        }
        for (var row : dto.getPotentialRows()) {
            out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD, row.getRowNumber(), MassUploadHeader.MEASURE_ID, err, null));
        }
    }

    /**
     * OH Account 검증용 유효 코드 Set.
     * account level 2 이면서 AC0052(Others KPIS Child)는 제외한 코드만 포함.
     */
    private Set<String> buildOhAccountValidCodes(Long nodeBusinessId) {
        return buildOhAccountValidCodes(loadActiveMeasureAccounts(nodeBusinessId));
    }

    private Set<String> buildOhAccountValidCodes(List<MeasureAccount> list) {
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
        return buildOhAccountNameEnToCodeMap(loadActiveMeasureAccounts(nodeBusinessId));
    }

    private Map<String, String> buildOhAccountNameEnToCodeMap(List<MeasureAccount> list) {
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
        return buildAccountByNameEnMap(loadActiveMeasureAccounts(nodeBusinessId));
    }

    private Map<String, MeasureAccount> buildAccountByNameEnMap(List<MeasureAccount> list) {
        Map<String, MeasureAccount> map = new LinkedHashMap<>();
        for (MeasureAccount a : list) {
            if (a.getNameEn() != null && !a.getNameEn().isBlank()) {
                map.put(a.getNameEn().trim().toLowerCase(), a);
            }
        }
        return map;
    }

    private List<MeasureAccount> loadActiveMeasureAccounts(Long nodeBusinessId) {
        return nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
    }

    private boolean isDepartmentValid(MeasureUploadRowDto measureRow,
                                      int rowNum,
                                      Map<String, String> departmentNameToCode,
                                      MassUploadValidationCollector out,
                                      String rowTrackingId,
                                      String rowMappingCode) {
        String raw = cellDepartment(measureRow);
        if (raw == null || raw.isBlank() || departmentNameToCode == null || departmentNameToCode.isEmpty()) {
            // 필수 여부는 레벨 검증에서 판단하고, 여기서는 "값이 있으면 유효한가"만 본다. lookup 비어 있으면 통과.
            return true;
        }
        if (departmentNameToCode.containsKey(raw.trim().toLowerCase())) {
            return true;
        }
        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.DEPARTMENT,
                MassUploadErrorCode.DEPARTMENT_INVALID, raw.trim(), rowTrackingId, rowMappingCode));
        return false;
    }

    private boolean isMeasureTypeValid(MeasureUploadRowDto measureRow,
                                       int rowNum,
                                       Map<String, String> measureTypeNameToCode,
                                       MassUploadValidationCollector out,
                                       String rowTrackingId,
                                       String rowMappingCode) {
        String raw = cell(measureRow, MassUploadHeader.MEASURE_TYPE);
        if (raw == null || raw.isBlank() || measureTypeNameToCode == null || measureTypeNameToCode.isEmpty()) {
            return true;
        }
        if (measureTypeNameToCode.containsKey(raw.trim().toLowerCase())) {
            return true;
        }
        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.MEASURE_TYPE,
                MassUploadErrorCode.MEASURE_TYPE_INVALID, raw.trim(), rowTrackingId, rowMappingCode));
        return false;
    }

    private boolean isLegalEntityValid(MeasureUploadRowDto measureRow,
                                       int rowNum,
                                       Map<String, String> legalEntityNameToCode,
                                       MassUploadValidationCollector out,
                                       String rowTrackingId,
                                       String rowMappingCode) {
        String raw = cell(measureRow, MassUploadHeader.LEGAL_ENTITY);
        if (raw == null || raw.isBlank() || legalEntityNameToCode == null || legalEntityNameToCode.isEmpty()) {
            return true;
        }
        if (legalEntityNameToCode.containsKey(raw.trim().toLowerCase())) {
            return true;
        }
        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.LEGAL_ENTITY,
                MassUploadErrorCode.LEGAL_ENTITY_INVALID, raw.trim(), rowTrackingId, rowMappingCode));
        return false;
    }

    private boolean isFrequencyValid(MeasureUploadRowDto measureRow,
                                     int rowNum,
                                     Map<String, String> frequencyNameToCode,
                                     MassUploadValidationCollector out,
                                     String rowTrackingId,
                                     String rowMappingCode) {
        String raw = cell(measureRow, MassUploadHeader.FREQUENCY);
        if (raw == null || raw.isBlank() || frequencyNameToCode == null || frequencyNameToCode.isEmpty()) {
            return true;
        }
        if (frequencyNameToCode.containsKey(raw.trim().toLowerCase())) {
            return true;
        }
        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.FREQUENCY,
                MassUploadErrorCode.FREQUENCY_INVALID, raw.trim(), rowTrackingId, rowMappingCode));
        return false;
    }

    private boolean isCustomizedValid(MeasureUploadRowDto measureRow,
                                      int rowNum,
                                      Map<String, String> customizedNameToCode,
                                      MassUploadValidationCollector out,
                                      String rowTrackingId,
                                      String rowMappingCode) {
        String raw = cell(measureRow, MassUploadHeader.CUSTOMIZED);
        if (raw == null || raw.isBlank() || customizedNameToCode == null || customizedNameToCode.isEmpty()) {
            return true;
        }
        if (customizedNameToCode.containsKey(raw.trim().toLowerCase())) {
            return true;
        }
        out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum, MassUploadHeader.CUSTOMIZED,
                MassUploadErrorCode.CUSTOMIZED_INVALID, raw.trim(), rowTrackingId, rowMappingCode));
        return false;
    }

    /**
     * 기등록 Measure: 시트 Module~Workstream~Project~Initiative 경로가 DB상 현재 소속 Initiative와 일치하는지 검증한다.
     * 경로가 DB 트리에 없으면 적용 단계에서 노드 신규 생성·이동으로 이어질 수 있어 정책상 거절한다.
     */
    private boolean isExistingMeasureSheetPathMatchesDbInitiative(MeasureUploadRowDto measureRow, int rowNum,
                                                                  NodeMeasure dbMeasure,
                                                                  Map<String, Long> initiativePathToId,
                                                                  List<MassUploadNotAppliedItemDto> notAppliedItems,
                                                                  String rowTrackingId, String rowMappingCode) {
        if (dbMeasure.getNodeInitiativeId() == null) {
            return true;
        }
        String moduleName = cell(measureRow, MassUploadHeader.MODULE);
        String workstreamName = cell(measureRow, MassUploadHeader.WORKSTREAM);
        String projectName = cell(measureRow, MassUploadHeader.PROJECT);
        String initiativeName = cell(measureRow, MassUploadHeader.INITIATIVE);
        if (workstreamName == null || workstreamName.isBlank()
                || initiativeName == null || initiativeName.isBlank()) {
            return true;
        }
        String modKey = (moduleName != null) ? moduleName.trim().toLowerCase() : "";
        String wsKey = workstreamName.trim().toLowerCase();
        String projKey = (projectName != null) ? projectName.trim().toLowerCase() : "";
        String pathKey = modKey + "|" + wsKey + "|" + projKey + "|" + initiativeName.trim().toLowerCase();
        Long sheetResolvedInitiativeId = initiativePathToId != null ? initiativePathToId.get(pathKey) : null;
        if (sheetResolvedInitiativeId == null
                || !java.util.Objects.equals(sheetResolvedInitiativeId, dbMeasure.getNodeInitiativeId())) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.INITIATIVE, MassUploadErrorCode.EXISTING_MEASURE_NODE_TREE_PATH_MISMATCH,
                    initiativeName.trim(), rowTrackingId, rowMappingCode));
            return false;
        }
        return true;
    }

    /**
     * 신규 Measure 이름 중복 검증: 시트 내 중복 + DB 중복.
     * <ol>
     *   <li>Module·Workstream·Project·Initiative 이름 조합 → ID 맵에서 initiativeId 를 찾아 (initiativeId|measureName) 키를 구성한다.</li>
     *   <li>이번 업로드에서 이미 본 키면 MEASURE_NAME_DUPLICATE_IN_SHEET → notApplied, false 반환.</li>
     *   <li>처음 보는 키면 seenKeys에 추가한 뒤 DB를 조회한다.</li>
     *   <li>DB에 동일 이름이 이미 있으면 MEASURE_NAME_DUPLICATE_WITH_DB → notApplied, false 반환.</li>
     * </ol>
     * Initiative 또는 Measure Name 셀이 비어 있으면 다른 검증에서 이미 필수값 오류로 처리되므로 여기서는 true 반환.
     */
    private boolean isNewMeasureNameAvailable(MeasureUploadRowDto measureRow, int rowNum,
                                              Map<String, Long> initiativePathToId,
                                              Set<String> seenKeys,
                                              List<MassUploadNotAppliedItemDto> notAppliedItems,
                                              String rowTrackingId,
                                              String rowMappingCode) {
        String moduleName = cell(measureRow, MassUploadHeader.MODULE);
        String workstreamName = cell(measureRow, MassUploadHeader.WORKSTREAM);
        String projectName = cell(measureRow, MassUploadHeader.PROJECT);
        String initiativeName = cell(measureRow, MassUploadHeader.INITIATIVE);
        String measureName = cell(measureRow, MassUploadHeader.MEASURE_NAME);
        if (initiativeName == null || initiativeName.isBlank()
                || measureName == null || measureName.isBlank()) {
            return true;
        }
        String modKey = (moduleName != null) ? moduleName.trim().toLowerCase() : "";
        String wsKey = (workstreamName != null) ? workstreamName.trim().toLowerCase() : "";
        String projKey = (projectName != null) ? projectName.trim().toLowerCase() : "";
        String pathKey = modKey + "|" + wsKey + "|" + projKey + "|" + initiativeName.trim().toLowerCase();
        Long initiativeId = initiativePathToId != null ? initiativePathToId.get(pathKey) : null;
        if (initiativeId == null) {
            // Initiative 자체가 존재하지 않으면 다른 검증 단계에서 처리되므로 여기서는 통과
            return true;
        }
        String nameKey = initiativeId + "|" + measureName.trim();
        if (seenKeys.contains(nameKey)) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_NAME, MassUploadErrorCode.MEASURE_NAME_DUPLICATE_IN_SHEET,
                    measureName.trim(), rowTrackingId, rowMappingCode));
            return false;
        }
        seenKeys.add(nameKey);
        if (nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(initiativeId, measureName.trim())) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_NAME, MassUploadErrorCode.MEASURE_NAME_DUPLICATE_WITH_DB,
                    measureName.trim(), rowTrackingId, rowMappingCode));
            return false;
        }
        return true;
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
    private boolean isModuleValid(Long nodeBusinessId,
                                  MeasureUploadRowDto measureRow, int rowNum,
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
        if (!isModuleStaffingEligible(nodeBusinessId, module)) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MODULE, MassUploadErrorCode.MODULE_STAFFING_NOT_ELIGIBLE, moduleName.trim(), rowTrackingId, rowMappingCode));
            return false;
        }
        return true;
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
     * Module staffing 사용자들이 현재 사업에서 역할별 배정 가능 후보인지 검증.
     */
    private boolean isModuleStaffingEligible(Long nodeBusinessId, NodeModule module) {
        if (nodeBusinessId == null || module == null) {
            log.debug("[MassUpload][Validation] module staffing eligibility skip | businessId={} moduleId={} moduleName={} reason=null-input",
                    nodeBusinessId, module != null ? module.getId() : null, module != null ? module.getName() : null);
            return false;
        }
        boolean pmoEligible = candidateQueryUseCase.isEligibleForStaffing(module.getPmoId(), nodeBusinessId, CandidateType.PMO);
        boolean leaderEligible = candidateQueryUseCase.isEligibleForStaffing(module.getModuleLeaderId(), nodeBusinessId, CandidateType.MODULE_LEADER);
        boolean controllerEligible = candidateQueryUseCase.isEligibleForStaffing(module.getModuleControllerId(), nodeBusinessId, CandidateType.MODULE_CONTROLLER);
        boolean boardCoachEligible = candidateQueryUseCase.isEligibleForStaffing(module.getBoardCoachId(), nodeBusinessId, CandidateType.BOARD_COACH);

        boolean allEligible = pmoEligible && leaderEligible && controllerEligible && boardCoachEligible;
        if (!allEligible) {
            log.debug("[MassUpload][Validation] module staffing not eligible | businessId={} moduleId={} moduleName={} pmo(userId={},eligible={}) moduleLeader(userId={},eligible={}) moduleController(userId={},eligible={}) boardCoach(userId={},eligible={})",
                    nodeBusinessId,
                    module.getId(),
                    module.getName(),
                    module.getPmoId(), pmoEligible,
                    module.getModuleLeaderId(), leaderEligible,
                    module.getModuleControllerId(), controllerEligible,
                    module.getBoardCoachId(), boardCoachEligible);
        }
        return allEligible;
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
     * Measure Upload 시트: Implementation Level 필수·파싱 가능(00/IL0 등). 전역 키 루프에서 기존/신규 공통으로 호출.
     */
    private boolean isImplementationLevelPresentAndValid(MeasureUploadRowDto measureRow, int rowNum,
                                                         List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
        if (levelCell == null || levelCell.isBlank()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_REQUIRED, null, rowTrackingId, rowMappingCode));
            return false;
        }
        MeasureLevelCode parsed = parseMeasureLevelCode(levelCell);
        if (parsed == null) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_INVALID, levelCell.trim(), rowTrackingId, rowMappingCode));
            return false;
        }
        return true;
    }

    /**
     * 기존 Measure(Measure ID 있음): 시트 Implementation Level과 DB measure_level_code가 동일해야 한다. 상향·하향 모두 다르면 notApplied.
     */
    private boolean isMeasureLevelUnchangedForExistingMeasure(MeasureUploadRowDto measureRow, int rowNum, NodeMeasure measure,
                                                              List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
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
        if (!requested.equals(current)) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_LEVEL_CHANGE_NOT_ALLOWED, levelCell, rowTrackingId, rowMappingCode));
            return false;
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
     * §3.5 표 — 레벨별 Measure Upload 필수(`필`) 컬럼. Status·Implementation Level은 별도 검증.
     */
    private static String firstMissingMeasureFieldForSpec(MeasureLevelCode level, MeasureUploadRowDto row) {
        if (row == null || level == null) {
            return MassUploadHeader.MEASURE_LEVEL;
        }
        for (String col : new String[]{
                MassUploadHeader.MODULE,
                MassUploadHeader.WORKSTREAM,
                MassUploadHeader.INITIATIVE,
                MassUploadHeader.MEASURE_NAME,
        }) {
            if (!isCellPresent(row, col)) {
                return col;
            }
        }
        if (level == MeasureLevelCode.IL0) {
            return null;
        }
        if (!isCellPresent(row, MassUploadHeader.MEASURE_TYPE)) {
            return MassUploadHeader.MEASURE_TYPE;
        }
        if (!isCellPresent(row, MassUploadHeader.LEGAL_ENTITY)) {
            return MassUploadHeader.LEGAL_ENTITY;
        }
        if (!isDepartmentCellPresent(row)) {
            return MassUploadHeader.DEPARTMENT;
        }
        if (!isCellPresent(row, MassUploadHeader.START_YEAR)) {
            return MassUploadHeader.START_YEAR;
        }
        if (!isCellPresent(row, MassUploadHeader.END_YEAR)) {
            return MassUploadHeader.END_YEAR;
        }
        if (!isCellPresent(row, MassUploadHeader.MEASURE_OWNER)) {
            return MassUploadHeader.MEASURE_OWNER;
        }
        if (level.ordinal() >= MeasureLevelCode.IL2.ordinal()) {
            if (!isCellPresent(row, MassUploadHeader.DESCRIPTION)) {
                return MassUploadHeader.DESCRIPTION;
            }
            for (String col : new String[]{
                    MassUploadHeader.FREQUENCY,
                    MassUploadHeader.OH_ACCOUNT,
                    MassUploadHeader.CUSTOMIZED,
                    MassUploadHeader.ASSUMPTION,
            }) {
                if (!isCellPresent(row, col)) {
                    return col;
                }
            }
        }
        return null;
    }

    private static boolean isDepartmentCellPresent(MeasureUploadRowDto row) {
        String d = cellDepartment(row);
        return d != null && !d.isBlank();
    }

    private boolean validateMeasureSheetRequiredFieldsByLevel(MeasureLevelCode level,
                                                              MeasureUploadRowDto measureRow,
                                                              int rowNum,
                                                              MassUploadValidationCollector out,
                                                              String rowTrackingId,
                                                              String rowMappingCode) {
        String missing = firstMissingMeasureFieldForSpec(level, measureRow);
        if (missing != null) {
            out.addNotApplied(notApplied(
                    MassUploadExcelParser.SHEET_MEASURE_UPLOAD,
                    rowNum,
                    missing,
                    MassUploadErrorCode.MEASURE_REQUIRED_FIELD_MISSING,
                    null,
                    rowTrackingId,
                    rowMappingCode));
            return false;
        }
        return true;
    }

    /** IL0: §3.5 `×` 컬럼에 값이 있으면 notApplied (lookup 통과 금지 — Frequency 등 선행 검증). */
    private boolean validateIl0MeasureForbiddenColumnsEmpty(MeasureUploadRowDto measureRow,
                                                            int rowNum,
                                                            MassUploadValidationCollector out,
                                                            String rowTrackingId,
                                                            String rowMappingCode) {
        for (String col : IL0_FORBIDDEN_MEASURE_HEADERS) {
            String v = cell(measureRow, col);
            if (v != null) {
                out.addNotApplied(notApplied(
                        MassUploadExcelParser.SHEET_MEASURE_UPLOAD,
                        rowNum,
                        col,
                        MassUploadErrorCode.MEASURE_IL0_FORBIDDEN_COLUMN_NOT_EMPTY,
                        v,
                        rowTrackingId,
                        rowMappingCode));
                return false;
            }
        }
        return true;
    }

    /**
     * IL0: §3.6.1 — 해당 그룹 키로 Task·Potential 시트에 데이터 행이 있으면 안 됨.
     */
    private boolean validateIl0MeasureHasNoTaskOrPotentialRows(MeasureTaskPotentialDto dto,
                                                               int rowNum,
                                                               MassUploadValidationCollector out,
                                                               String rowTrackingId,
                                                               String rowMappingCode,
                                                               boolean measureIdKeyOnSheet) {
        if (dto == null) {
            return true;
        }
        boolean hasTask = dto.getTaskRows() != null && !dto.getTaskRows().isEmpty();
        boolean hasPot = dto.getPotentialRows() != null && !dto.getPotentialRows().isEmpty();
        if (!hasTask && !hasPot) {
            return true;
        }
        String groupField = measureIdKeyOnSheet ? MassUploadHeader.MEASURE_ID : MassUploadHeader.MAPPING_CODE;
        if (dto.getTaskRows() != null) {
            for (TaskUploadRowDto t : dto.getTaskRows()) {
                out.addNotApplied(notApplied(
                        MassUploadExcelParser.SHEET_TASK_UPLOAD,
                        t.getRowNumber(),
                        groupField,
                        MassUploadErrorCode.MEASURE_IL0_TASK_SHEET_NOT_ALLOWED,
                        null,
                        rowTrackingId,
                        rowMappingCode));
            }
        }
        if (dto.getPotentialRows() != null) {
            for (PotentialUploadRowDto p : dto.getPotentialRows()) {
                out.addNotApplied(notApplied(
                        MassUploadExcelParser.SHEET_POTENTIAL_UPLOAD,
                        p.getRowNumber(),
                        groupField,
                        MassUploadErrorCode.MEASURE_IL0_POTENTIAL_SHEET_NOT_ALLOWED,
                        null,
                        rowTrackingId,
                        rowMappingCode));
            }
        }
        if (!out.isNotAppliedRow(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum)) {
            out.addNotApplied(notApplied(
                    MassUploadExcelParser.SHEET_MEASURE_UPLOAD,
                    rowNum,
                    MassUploadHeader.MEASURE_LEVEL,
                    MassUploadErrorCode.MEASURE_IL0_SUBSHEETS_NOT_ALLOWED,
                    null,
                    rowTrackingId,
                    rowMappingCode));
        }
        return false;
    }

    /**
     * 신규 행(Measure ID 없음): Implementation Level이 IL2 이상이면 시트 기준으로만 필수 검사.
     * (DB에 Measure가 없으므로 시트에 Task 1개·Potential 1개가 있어야 함.)
     */
    private boolean isNewRowLevelRequirementMet(MeasureUploadRowDto measureRow, int rowNum, MeasureTaskPotentialDto dto,
                                               List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        String levelCell = cell(measureRow, MassUploadHeader.MEASURE_LEVEL);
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
        if (!hasTaskInSheet) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_IL2_TASK_ROW_REQUIRED, levelCell, rowTrackingId, rowMappingCode));
            return false;
        }
        if (!hasPotentialInSheet) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_LEVEL, MassUploadErrorCode.MEASURE_IL2_POTENTIAL_ROW_REQUIRED, levelCell, rowTrackingId, rowMappingCode));
            return false;
        }
        return true;
    }

    /**
     * Task 시트 검증 실패 시 동일 그룹의 Measure Upload 행도 적용 제외(이미 Measure 행이 실패한 경우는 생략).
     */
    private static void addMeasureRowNotAppliedDueToTaskIfNeeded(MeasureUploadRowDto measureRow,
                                                                 MassUploadValidationCollector out,
                                                                 String rowTrackingId,
                                                                 String rowMappingCode) {
        if (measureRow == null || out.isNotAppliedRow(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, measureRow.getRowNumber())) {
            return;
        }
        String mid = cell(measureRow, MassUploadHeader.MEASURE_ID);
        String mcode = cell(measureRow, MassUploadHeader.MAPPING_CODE);
        String field = (mid != null && !mid.isBlank()) ? MassUploadHeader.MEASURE_ID : MassUploadHeader.MAPPING_CODE;
        String value = (mid != null && !mid.isBlank()) ? mid.trim()
                : (mcode != null && !mcode.isBlank() ? mcode.trim() : null);
        out.addNotApplied(notApplied(
                MassUploadExcelParser.SHEET_MEASURE_UPLOAD,
                measureRow.getRowNumber(),
                field,
                MassUploadErrorCode.MEASURE_ROW_NOT_APPLIED_DUE_TO_TASK_SHEET,
                value,
                rowTrackingId,
                rowMappingCode));
    }

    /**
     * IL1·Task 시트: Plan 필드만 허용. Act/FC·Issues & Remarks 금지, No·Action·Plan 일자 필수.
     */
    private boolean validateIl1TaskRows(MeasureTaskPotentialDto dto, MassUploadValidationCollector out) {
        if (dto == null || dto.getTaskRows() == null || dto.getTaskRows().isEmpty()) {
            return true;
        }
        boolean ok = true;
        for (TaskUploadRowDto row : dto.getTaskRows()) {
            boolean forbidden = false;
            if (cellTask(row, MassUploadHeader.START) != null) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), MassUploadHeader.START,
                        MassUploadErrorCode.TASK_IL1_PLAN_ONLY_VIOLATION, cellTask(row, MassUploadHeader.START)));
                forbidden = true;
                ok = false;
            }
            if (cellTask(row, MassUploadHeader.END) != null) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), MassUploadHeader.END,
                        MassUploadErrorCode.TASK_IL1_PLAN_ONLY_VIOLATION, cellTask(row, MassUploadHeader.END)));
                forbidden = true;
                ok = false;
            }
            if (cellTask(row, MassUploadHeader.REMARKS) != null) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), MassUploadHeader.REMARKS,
                        MassUploadErrorCode.TASK_IL1_PLAN_ONLY_VIOLATION, cellTask(row, MassUploadHeader.REMARKS)));
                forbidden = true;
                ok = false;
            }
            if (forbidden) {
                continue;
            }
            String missing = firstMissingTaskColumn(row,
                    MassUploadHeader.TASK_TRACKING_ID,
                    MassUploadHeader.ACTION,
                    MassUploadHeader.PLAN_START,
                    MassUploadHeader.PLAN_END);
            if (missing != null) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), missing,
                        MassUploadErrorCode.TASK_IL1_REQUIRED_FIELD_MISSING, null));
                ok = false;
                continue;
            }
            if (!isTaskDateOrderValid(row, false, out)) {
                ok = false;
            }
        }
        return ok;
    }

    /**
     * IL2·Task 시트: Issues & Remarks 제외 필수. No·Action·Plan·Act/FC 일자·Task Status.
     */
    private boolean validateIl2TaskRows(MeasureTaskPotentialDto dto, MassUploadValidationCollector out) {
        if (dto == null || dto.getTaskRows() == null || dto.getTaskRows().isEmpty()) {
            return true;
        }
        boolean ok = true;
        for (TaskUploadRowDto row : dto.getTaskRows()) {
            String missing = firstMissingTaskColumn(row,
                    MassUploadHeader.TASK_TRACKING_ID,
                    MassUploadHeader.ACTION,
                    MassUploadHeader.PLAN_START,
                    MassUploadHeader.PLAN_END,
                    MassUploadHeader.START,
                    MassUploadHeader.END,
                    MassUploadHeader.TASK_STATUS);
            if (missing != null) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(), missing,
                        MassUploadErrorCode.TASK_IL2_REQUIRED_FIELD_MISSING, null));
                ok = false;
                continue;
            }
            if (!isTaskDateOrderValid(row, true, out)) {
                ok = false;
            }
        }
        return ok;
    }

    /**
     * Task Plan 날짜 순서(종료 >= 시작) 검증. IL2는 Act/FC 날짜도 검사.
     * 파싱 불가 날짜는 Apply 단계에서 별도 오류로 처리되므로 여기서는 skip.
     */
    private boolean isTaskDateOrderValid(TaskUploadRowDto row, boolean checkActFc,
                                         MassUploadValidationCollector out) {
        boolean ok = true;
        LocalDate planStart = parseTaskDate(cellTask(row, MassUploadHeader.PLAN_START));
        LocalDate planEnd   = parseTaskDate(cellTask(row, MassUploadHeader.PLAN_END));
        if (planStart != null && planEnd != null && planEnd.isBefore(planStart)) {
            out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(),
                    MassUploadHeader.PLAN_END, MassUploadErrorCode.TASK_DATE_ORDER_INVALID,
                    "Plan 종료일(" + planEnd + ") < 시작일(" + planStart + ")"));
            ok = false;
        }
        if (checkActFc) {
            LocalDate actStart = parseTaskDate(cellTask(row, MassUploadHeader.START));
            LocalDate actEnd   = parseTaskDate(cellTask(row, MassUploadHeader.END));
            if (actStart != null && actEnd != null && actEnd.isBefore(actStart)) {
                out.addNotApplied(notApplied(MassUploadExcelParser.SHEET_TASK_UPLOAD, row.getRowNumber(),
                        MassUploadHeader.END, MassUploadErrorCode.TASK_DATE_ORDER_INVALID,
                        "Act/FC 종료일(" + actEnd + ") < 시작일(" + actStart + ")"));
                ok = false;
            }
        }
        return ok;
    }

    private static LocalDate parseTaskDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static String firstMissingTaskColumn(TaskUploadRowDto row, String... cols) {
        for (String col : cols) {
            if (cellTask(row, col) == null) {
                return col;
            }
        }
        return null;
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

    /** IL0일 때 시트의 Status는 필수이며 Not Started만 허용. */
    private static final String STATUS_NOT_STARTED = "Not Started";

    private boolean isIl0StatusAllowed(MeasureUploadRowDto measureRow, int rowNum, boolean isIl0,
                                       List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        if (!isIl0) {
            return true;
        }
        String statusCell = cell(measureRow, MassUploadHeader.MEASURE_STATUS);
        if (statusCell == null || statusCell.isBlank()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_STATUS, MassUploadErrorCode.MEASURE_STATUS_REQUIRED, null, rowTrackingId, rowMappingCode));
            return false;
        }
        if (statusCell.trim().equalsIgnoreCase(STATUS_NOT_STARTED)) {
            return true;
        }
        notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                MassUploadHeader.MEASURE_STATUS, MassUploadErrorCode.MEASURE_IL0_STATUS_MUST_BE_NOT_STARTED, statusCell.trim(), rowTrackingId, rowMappingCode));
        return false;
    }

    private static boolean isIl1OrIl2LevelCode(String measureLevelCode) {
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            return false;
        }
        return MeasureLevelCode.IL1.getCode().equals(measureLevelCode) || MeasureLevelCode.IL2.getCode().equals(measureLevelCode);
    }

    /**
     * IL1·IL2일 때 시트의 Status는 필수이며 Started 또는 Dropped만 허용.
     * 빈 칸·Not Started(Ready)·그 외 값은 notApplied.
     */
    private boolean isIl1OrIl2StatusAllowed(MeasureUploadRowDto measureRow, int rowNum, boolean isIl1OrIl2,
                                            List<MassUploadNotAppliedItemDto> notAppliedItems, String rowTrackingId, String rowMappingCode) {
        if (!isIl1OrIl2) {
            return true;
        }
        String statusCell = cell(measureRow, MassUploadHeader.MEASURE_STATUS);
        if (statusCell == null || statusCell.isBlank()) {
            notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                    MassUploadHeader.MEASURE_STATUS, MassUploadErrorCode.MEASURE_STATUS_REQUIRED, null, rowTrackingId, rowMappingCode));
            return false;
        }
        String trimmed = statusCell.trim();
        if (trimmed.equalsIgnoreCase(ComMeasureStatusCode.START.getName())
                || trimmed.equalsIgnoreCase(ComMeasureStatusCode.DROP.getName())) {
            return true;
        }
        notAppliedItems.add(notApplied(MassUploadExcelParser.SHEET_MEASURE_UPLOAD, rowNum,
                MassUploadHeader.MEASURE_STATUS, MassUploadErrorCode.MEASURE_IL1_STATUS_MUST_BE_STARTED_OR_DROPPED, trimmed, rowTrackingId, rowMappingCode));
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
                if (val == null || val.isBlank() || "0".equals(val.trim())) {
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

    /**
     * 요청 레벨에 §3.5 `필` Measure 행 필드가 모두 있는지. IL0는 Module·Workstream·Initiative·Measure Name 등만(타입·연도 등은 선택).
     */
    private static boolean hasRequiredMeasureRowFieldsForLevel(MeasureUploadRowDto row, MeasureLevelCode requestedLevel) {
        return firstMissingMeasureFieldForSpec(requestedLevel, row) == null;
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

    /** Measure 행에서 Department 컬럼 값 반환. */
    private static String cellDepartment(MeasureUploadRowDto row) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        return MassUploadCellUtil.getCellValueByHeader(row.getCells(), MassUploadHeader.DEPARTMENT);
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
