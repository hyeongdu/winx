package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement;
import com.lge.winx.biz.lookup.persistence.entity.MeasureAccount;
import com.lge.winx.biz.lookup.persistence.entity.MeasureCustomized;
import com.lge.winx.biz.lookup.persistence.entity.MeasureFrequency;
import com.lge.winx.biz.lookup.persistence.entity.MeasureType;
import com.lge.winx.biz.lookup.persistence.port.LookUpCodeQueryPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.TargetInitiativeWithStaffing;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadApplyResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.PotentialUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TaskUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadCellUtil;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelUpRequestUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.CostCenterCode;
import com.lge.winx.common.enums.LegalEntityCode;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureStatusPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Mass Upload 적용 단계 (스펙 3). 검증 통과 건만 DB 반영.
 *
 * <h3>처리 순서 (apply() 기준)</h3>
 * <ol>
 *   <li><b>준비</b> — applied 키 수집, updId 결정</li>
 *   <li><b>buildApplyContext</b> — Lookup 맵(name_en→code 등) + 노드 트리(Module/Workstream/Project/Initiative) 한 번 로드 후 이름·부모 기준 인덱스 구성</li>
 *   <li><b>prepareTreeAndMeasures</b> — 적용 키마다 엑셀 Module/WS/Project/Initiative 기준으로 트리 확정(없으면 생성), 기존 Measure는 Initiative 다를 때 이동, 키별 타깃 Initiative를 ctx에 저장</li>
 *   <li><b>Measure 적용 루프</b> — applied 키 순서대로:
 *     <ul>
 *       <li>기존 Measure(trackingId 있음) → applyMeasureUpdate (IL0 필드 갱신, status 레벨별 제한)</li>
 *       <li>신규 Measure(trackingId 없음) → applyMeasureCreate (ctx의 타깃 Initiative 사용, 없으면 Temp fallback → IL0/IL1 필드 반영)</li>
 *       <li>해당 Measure가 IL1 이상이면 Task/Potential 행 적용 (applyTaskRows, applyPotentialRows)</li>
 *     </ul>
 *   </li>
 *   <li><b>반환</b> — 신규 Measure의 mappingCode→trackingId (응답 applied.items 반영용)</li>
 * </ol>
 *
 * <p>신규 Measure는 ctx.getTargetContext(key)로 엑셀 행의 Module/Workstream/Project/Initiative에 해당하는 Initiative에 생성되며,
 * 해당 경로가 없으면 NodeCreateUseCase로 Workstream/Project/Initiative를 생성한 뒤 그 Initiative에 매핑한다.</p>
 *
 * <h3>기존 Measure(Measure ID 있음) 레벨 규칙</h3>
 * <ul>
 *   <li><b>레벨 하향 불가</b> — Apply 단계에서는 measure_level_code를 변경하지 않음. 기존 Measure 업데이트 시 레벨을 내리는 동작은 하지 않음.</li>
 *   <li><b>레벨 상향</b> — Mass Upload에서는 레벨을 올리지 않음. 레벨 상향은 승인 플로우에서 하며, 각 레벨별 필수값은 MeasureLevelValidationUseCase(IL1 등)에서 검증함.</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadApplyService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;
    private final NodeTreeQueryPort nodeTreeQueryPort;
    private final NodeCreateUseCase nodeCreateUseCase;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final TaskExecutionSaveUseCase taskExecutionSaveUseCase;
    private final PotentialExecutionSaveUseCase potentialExecutionSaveUseCase;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;
    private final UserQueryPort userQueryPort;
    private final MeasureStatusPort measureStatusPort;
    private final MeasureLevelUpRequestUseCase measureLevelUpRequestUseCase;


    private static final String DEFAULT_UPDATER = "SYSTEM";
    /**
     * 검증 결과의 applied 건만 순서대로 적용.
     * <p>오케스트레이션: 적용 대상 확인 → 컨텍스트 구성 → 트리 준비 → Measure/Task/Potential 반영.</p>
     *
     * @param nodeBusinessId   사업 ID
     * @param map              MapBuilder 결과
     * @param validationResult 검증 결과
     * @return 신규 Measure의 mappingCode→trackingId (응답 applied.items 반영용)
     */
    public MassUploadApplyResult apply(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                       MassUploadValidationResult validationResult) {
        Map<String, String> mappingCodeToTrackingId = new LinkedHashMap<>();
        if (map == null || validationResult == null) {
            return MassUploadApplyResult.builder().mappingCodeToTrackingId(mappingCodeToTrackingId).build();
        }
        Set<String> appliedKeys = collectAppliedKeys(validationResult);
        if (appliedKeys.isEmpty()) {
            log.info("[MassUpload] apply skip (no applied keys) | nodeBusinessId={}", nodeBusinessId);
            return MassUploadApplyResult.builder().mappingCodeToTrackingId(mappingCodeToTrackingId).build();
        }

        log.info("[MassUpload] apply start | nodeBusinessId={} appliedKeysCount={} keys={}", nodeBusinessId, appliedKeys.size(), appliedKeys);
        String updId = resolveUpdId();
        log.debug("[MassUpload] building apply context | nodeBusinessId={}", nodeBusinessId);
        ApplyContext ctx = buildApplyContext(nodeBusinessId, map, validationResult);
        log.debug("[MassUpload] preparing tree and measures | nodeBusinessId={}", nodeBusinessId);
        prepareTreeAndMeasures(nodeBusinessId, map, validationResult, ctx, updId);
        log.debug("[MassUpload] applying measures/tasks/potentials loop | nodeBusinessId={}", nodeBusinessId);
        applyMeasuresTasksAndPotentials(nodeBusinessId, map, appliedKeys, validationResult, ctx, updId, mappingCodeToTrackingId);
        log.info("[MassUpload] apply finished | nodeBusinessId={} newMeasureCount={}", nodeBusinessId, mappingCodeToTrackingId.size());

        return MassUploadApplyResult.builder().mappingCodeToTrackingId(mappingCodeToTrackingId).build();
    }

    /** 적용 단계 수정자 ID. 요청 컨텍스트 없으면 "mass-upload". */
    private static String resolveUpdId() {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        return (updId != null && !updId.isBlank()) ? updId : DEFAULT_UPDATER;
    }

    /**
     * 적용 대상 키 순서대로 Measure(수정/신규) 반영 후, IL1 이상이면 Task/Potential 반영.
     * 신규 Measure의 mappingCode→trackingId는 mappingCodeToTrackingId에 누적.
     */
    private void applyMeasuresTasksAndPotentials(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                                 Set<String> appliedKeys, MassUploadValidationResult validationResult,
                                                 ApplyContext ctx, String updId, Map<String, String> mappingCodeToTrackingId) {
        boolean firstRowLogged = false;
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            if (!appliedKeys.contains(key)) {
                continue;
            }
            MeasureTaskPotentialDto dto = entry.getValue();
            if (dto.getMeasureRow() == null) {
                continue;
            }

            if (!firstRowLogged) {
                logFirstAppliedRow(key, dto.getMeasureRow());
                firstRowLogged = true;
            }

            String trackingId = resolveTrackingIdForKey(key, validationResult);
            if (trackingId != null && !trackingId.isBlank()) {
                log.debug("[MassUpload] applying measure update | key={} trackingId={}", key, trackingId);
                applyMeasureUpdate(nodeBusinessId, trackingId, dto, updId, ctx);
            } else {
                log.debug("[MassUpload] applying measure create | key={}", key);
                String newTrackingId = applyMeasureCreate(nodeBusinessId, key, dto, updId, ctx);
                if (newTrackingId != null && dto.getMeasureRow() != null) {
                    String mappingCode = cell(dto.getMeasureRow(), MassUploadHeader.MAPPING_CODE);
                    if (mappingCode != null && !mappingCode.isBlank()) {
                        mappingCodeToTrackingId.put(mappingCode.trim(), newTrackingId);
                    }
                }
            }

            String effectiveTrackingId = trackingId != null && !trackingId.isBlank()
                    ? trackingId
                    : mappingCodeToTrackingId.get(cell(dto.getMeasureRow(), MassUploadHeader.MAPPING_CODE));
            if (effectiveTrackingId != null) {
                Optional<NodeMeasure> measureForLevel = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(effectiveTrackingId, nodeBusinessId);
                if (measureForLevel.isPresent() && !MeasureLevelCode.IL0.getCode().equals(measureForLevel.get().getMeasureLevelCode())) {
                    log.debug("[MassUpload] applying task/potential rows | key={} trackingId={} level={} taskRows={} potentialRows={}",
                            key, effectiveTrackingId, measureForLevel.get().getMeasureLevelCode(),
                            dto.getTaskRows() != null ? dto.getTaskRows().size() : 0,
                            dto.getPotentialRows() != null ? dto.getPotentialRows().size() : 0);
                    applyTaskRows(nodeBusinessId, effectiveTrackingId, measureForLevel.get().getMeasureLevelCode(), dto, ctx.getTaskStatusNameEnToCode());
                    applyPotentialRows(nodeBusinessId, effectiveTrackingId, measureForLevel.get(), dto, ctx.getAccountByNameEn());
                }
            }
        }
    }

    /** 첫 번째 적용 행 디버그 로그 (Year 등 미반영 원인 확인용). */
    private void logFirstAppliedRow(String key, MeasureUploadRowDto row) {
        String startYearCell = cell(row, MassUploadHeader.START_YEAR);
        String endYearCell = cell(row, MassUploadHeader.END_YEAR);
        log.info("[MassUpload] first applied row data | key={} | cells={}", key, row.getCells());
        log.info("[MassUpload] first row parsed | startYearRaw={} endYearRaw={} startYear={} endYear={} | measureType={} legalEntity={} costCenter={} descriptionPresent={} ohAccount={}",
                startYearCell, endYearCell, parseYear(startYearCell), parseYear(endYearCell),
                cell(row, MassUploadHeader.MEASURE_TYPE), cell(row, MassUploadHeader.LEGAL_ENTITY), cellCostCenterOrDepartment(row),
                cell(row, MassUploadHeader.DESCRIPTION) != null, cell(row, MassUploadHeader.OH_ACCOUNT));
    }

    private Set<String> collectAppliedKeys(MassUploadValidationResult validationResult) {
        Set<String> keys = new java.util.LinkedHashSet<>();
        for (MassUploadAppliedItemDto item : validationResult.getAppliedItems()) {
            if (!MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(item.getSheet())) {
                continue;
            }
            String key = item.getTrackingId() != null && !item.getTrackingId().isBlank()
                    ? item.getTrackingId()
                    : item.getMappingCode();
            if (key != null && !key.isBlank()) {
                keys.add(key);
            }
        }
        return keys;
    }

    /**
     * Lookup 맵 + 노드 트리(Module/Workstream/Project/Initiative) 한 번 로드 후 이름·부모 기준 인덱스 구성.
     */
    private ApplyContext buildApplyContext(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                           MassUploadValidationResult validationResult) {
        ApplyContext ctx = new ApplyContext();
        ctx.setMeasureTypeNameEnToCode(buildMeasureTypeNameEnToCodeMap(nodeBusinessId));
        ctx.setLegalEntityNameEnToCode(comCodeQueryUseCase.getLegalEntityNameEnToCodeMap());
        ctx.setCostCenterNameEnToCode(comCodeQueryUseCase.getCostCenterNameEnToCodeMap());
        ctx.setTaskStatusNameEnToCode(comCodeQueryUseCase.getTaskStatusNameEnToCodeMap());
        ctx.setAccountByNameEn(buildAccountByNameEnMap(nodeBusinessId));
        ctx.setFrequencyNameEnToCode(buildFrequencyNameEnToCodeMap(nodeBusinessId));
        ctx.setCustomizedNameToCode(buildCustomizedNameToCodeMap(nodeBusinessId));
        ctx.setOhAccountValidCodes(buildOhAccountValidCodes(nodeBusinessId));
        ctx.setOhAccountNameEnToCode(buildOhAccountNameEnToCodeMap(nodeBusinessId));

        // 노드 트리 한 번 로드 후 이름(·부모) 기준 인덱스 구성
        List<NodeModule> modules = nodeTreeQueryPort.findModulesByBusinessId(nodeBusinessId);
        for (NodeModule m : modules) {
            if (m.getName() != null && !m.getName().isBlank()) {
                ctx.getModuleByName().put(m.getName().trim().toLowerCase(), m);
            }
        }
        if (modules.isEmpty()) {
            return ctx;
        }
        List<Long> moduleIds = modules.stream().map(NodeModule::getId).toList();
        List<NodeWorkstream> workstreams = nodeTreeQueryPort.findWorkstreamsByModuleIds(moduleIds);
        for (NodeWorkstream w : workstreams) {
            if (w.getName() != null && !w.getName().isBlank()) {
                ctx.getWorkstreamByKey().put(w.getNodeModuleId() + ":" + w.getName().trim().toLowerCase(), w);
            }
        }
        List<Long> workstreamIds = workstreams.stream().map(NodeWorkstream::getId).toList();
        List<NodeProject> projects = nodeTreeQueryPort.findProjectsByWorkstreamIds(workstreamIds);
        for (NodeProject p : projects) {
            if (p.getName() != null && !p.getName().isBlank()) {
                ctx.getProjectByKey().put(p.getNodeWorkstreamId() + ":" + p.getName().trim().toLowerCase(), p);
            }
        }
        List<NodeInitiative> initiatives = nodeTreeQueryPort.findInitiativesByBusinessId(nodeBusinessId);
        for (NodeInitiative i : initiatives) {
            if (i.getName() == null || i.getName().isBlank()) {
                continue;
            }
            String nameLower = i.getName().trim().toLowerCase();
            if (i.getNodeProjectId() != null) {
                ctx.getInitiativeByProjectKey().put(i.getNodeProjectId() + ":" + nameLower, i);
            }
            if (i.getNodeWorkstreamId() != null) {
                ctx.getInitiativeByWorkstreamKey().put(i.getNodeWorkstreamId() + ":" + nameLower, i);
            }
        }
        return ctx;
    }

    /**
     * 적용 키마다 엑셀 행의 Module/Workstream/Project/Initiative 경로를 확정하고, 키별 타깃 Initiative를 ctx에 넣음.
     * <ul>
     *   <li>Module은 이름으로 조회(검증에서 이미 존재·staffing 확인됨).</li>
     *   <li>Workstream/Project/Initiative는 이름으로 찾고 없으면 NodeCreateUseCase로 생성(staffing은 상위에서 상속).</li>
     *   <li>기존 Measure(trackingId 있음)인데 엑셀 Initiative와 다르면 해당 Initiative로 이동(updateTemporaryForIL0).</li>
     * </ul>
     */
    private void prepareTreeAndMeasures(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                        MassUploadValidationResult validationResult, ApplyContext ctx, String updId) {
        Set<String> appliedKeys = collectAppliedKeys(validationResult);
        for (String key : appliedKeys) {
            MeasureTaskPotentialDto dto = map.get(key);
            if (dto == null || dto.getMeasureRow() == null) {
                continue;
            }
            MeasureUploadRowDto row = dto.getMeasureRow();
            String moduleName = cell(row, MassUploadHeader.MODULE);
            if (moduleName == null || moduleName.isBlank()) {
                continue;
            }
            NodeModule module = ctx.getModuleByName().get(moduleName.trim().toLowerCase());
            if (module == null) {
                continue;
            }
            // WS/Project/Initiative 찾거나 생성 → 타깃 Initiative + staffing 저장
            TargetInitiativeWithStaffing target = resolveOrCreateInitiativePath(nodeBusinessId, ctx, module,
                    cell(row, MassUploadHeader.WORKSTREAM),
                    cell(row, MassUploadHeader.PROJECT),
                    cell(row, MassUploadHeader.INITIATIVE));
            if (target != null) {
                ctx.putTargetContext(key, target);
            }
            // 기존 Measure인데 엑셀 Initiative와 다르면 해당 Initiative로 이동
            String trackingId = resolveTrackingIdForKey(key, validationResult);
            if (trackingId != null && !trackingId.isBlank()) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
                if (measureOpt.isPresent() && target != null
                        && !java.util.Objects.equals(measureOpt.get().getNodeInitiativeId(), target.getInitiativeContext().getInitiativeId())) {
                    moveMeasureToInitiative(measureOpt.get(), target.getInitiativeContext(), updId);
                }
            }
        }
    }

    /**
     * 엑셀 행의 Workstream/Project/Initiative 이름으로 경로를 찾거나, 없으면 생성 후 타깃 Initiative + staffing 반환.
     * <p>순서: Module(이미 있음) → Workstream(찾기/생성) → Project(선택, 찾기/생성) → Initiative(찾기/생성).
     * Staffing은 Module → Workstream → Project 순으로 상속.</p>
     *
     * @return Workstream 또는 Initiative 이름이 비어 있으면 null
     */
    private TargetInitiativeWithStaffing resolveOrCreateInitiativePath(Long nodeBusinessId, ApplyContext ctx, NodeModule module,
                                                              String workstreamName, String projectName, String initiativeName) {
        if ((workstreamName == null || workstreamName.isBlank()) || (initiativeName == null || initiativeName.isBlank())) {
            return null;
        }
        // 1) Workstream: 인덱스에 있으면 사용, 없으면 생성 후 맵에 추가
        String wsNameLower = workstreamName.trim().toLowerCase();
        String wsKey = module.getId() + ":" + wsNameLower;
        NodeWorkstream workstream = ctx.getWorkstreamByKey().get(wsKey);
        if (workstream == null) {
            NodeCreateCommand cmd = new NodeCreateCommand(
                    NodeType.WORKSTREAM,
                    workstreamName.trim(),
                    NodeType.MODULE,
                    module.getId(),
                    nodeBusinessId,
                    module.getPmoId(),
                    module.getModuleLeaderId(),
                    module.getModuleControllerId(),
                    module.getBoardCoachId(),
                    null);
            NodeCreateResult res = nodeCreateUseCase.create(cmd);
            workstream = nodeTreeQueryPort.findWorkstreamsByModuleIds(List.of(module.getId())).stream()
                    .filter(w -> w.getId().equals(res.getId()))
                    .findFirst()
                    .orElseThrow(() -> {
                        String msg = "Workstream not found after create: id=" + res.getId();
                        log.error("[MassUpload] {}", msg);
                        return new CustomApiException(BaseErrorCode.ETC_ERROR, msg);
                    });
            ctx.getWorkstreamByKey().put(wsKey, workstream);
        }
        Long workstreamId = workstream.getId();
        Long projectId = null;
        NodeProject project = null;
        // 2) Project(선택): 있으면 찾기/생성, 없으면 Initiative는 Workstream 직하위
        if (projectName != null && !projectName.isBlank()) {
            String prjNameLower = projectName.trim().toLowerCase();
            String prjKey = workstreamId + ":" + prjNameLower;
            project = ctx.getProjectByKey().get(prjKey);
            if (project == null) {
                NodeCreateCommand cmd = new NodeCreateCommand(
                        NodeType.PROJECT,
                        projectName.trim(),
                        NodeType.WORKSTREAM,
                        workstreamId,
                        nodeBusinessId,
                        workstream.getPmoId(),
                        workstream.getModuleLeaderId(),
                        workstream.getModuleControllerId(),
                        workstream.getBoardCoachId(),
                        null);
                NodeCreateResult res = nodeCreateUseCase.create(cmd);
                project = nodeTreeQueryPort.findProjectsByWorkstreamIds(List.of(workstreamId)).stream()
                        .filter(p -> p.getId().equals(res.getId()))
                        .findFirst()
                        .orElseThrow(() -> {
                            String msg = "Project not found after create: id=" + res.getId();
                            log.error("[MassUpload] {}", msg);
                            return new CustomApiException(BaseErrorCode.ETC_ERROR, msg);
                        });
                ctx.getProjectByKey().put(prjKey, project);
            }
            projectId = project.getId();
        }
        // 3) Initiative: Project 있으면 Project 하위, 없으면 Workstream 직하위
        String iniNameLower = initiativeName.trim().toLowerCase();
        NodeInitiative initiative;
        if (projectId != null) {
            String iniKey = projectId + ":" + iniNameLower;
            initiative = ctx.getInitiativeByProjectKey().get(iniKey);
            if (initiative == null) {
                NodeCreateCommand cmd = new NodeCreateCommand(
                        NodeType.INITIATIVE,
                        initiativeName.trim(),
                        NodeType.PROJECT,
                        projectId,
                        nodeBusinessId,
                        project.getPmoId(),
                        project.getModuleLeaderId(),
                        project.getModuleControllerId(),
                        project.getBoardCoachId(),
                        null);
                NodeCreateResult res = nodeCreateUseCase.create(cmd);
                initiative = nodeTreeQueryPort.findInitiativesByBusinessId(nodeBusinessId).stream()
                        .filter(i -> i.getId().equals(res.getId()))
                        .findFirst()
                        .orElseThrow(() -> {
                            String msg = "Initiative not found after create: id=" + res.getId();
                            log.error("[MassUpload] {}", msg);
                            return new CustomApiException(BaseErrorCode.ETC_ERROR, msg);
                        });
                ctx.getInitiativeByProjectKey().put(iniKey, initiative);
            }
        } else {
            // Initiative under Workstream (no Project)
            String iniKey = workstreamId + ":" + iniNameLower;
            initiative = ctx.getInitiativeByWorkstreamKey().get(iniKey);
            if (initiative == null) {
                NodeCreateCommand cmd = new NodeCreateCommand(
                        NodeType.INITIATIVE,
                        initiativeName.trim(),
                        NodeType.WORKSTREAM,
                        workstreamId,
                        nodeBusinessId,
                        workstream.getPmoId(),
                        workstream.getModuleLeaderId(),
                        workstream.getModuleControllerId(),
                        workstream.getBoardCoachId(),
                        null);
                NodeCreateResult res = nodeCreateUseCase.create(cmd);
                initiative = nodeTreeQueryPort.findInitiativesByBusinessId(nodeBusinessId).stream()
                        .filter(i -> i.getId().equals(res.getId()))
                        .findFirst()
                        .orElseThrow(() -> {
                            String msg = "Initiative not found after create: id=" + res.getId();
                            log.error("[MassUpload] {}", msg);
                            return new CustomApiException(BaseErrorCode.ETC_ERROR, msg);
                        });
                ctx.getInitiativeByWorkstreamKey().put(iniKey, initiative);
            }
        }
        InitiativeContextDto initiativeContext = new InitiativeContextDto(
                nodeBusinessId,
                null,
                module.getId(),
                module.getName(),
                workstreamId,
                workstream.getName(),
                projectId,
                project != null ? project.getName() : null,
                initiative.getId(),
                initiative.getName());
        return new TargetInitiativeWithStaffing(
                initiativeContext,
                initiative.getPmoId(),
                initiative.getModuleLeaderId(),
                initiative.getModuleControllerId(),
                initiative.getBoardCoachId());
    }

    /** 기존 Measure를 다른 Initiative로 이동. nodeInitiativeId 등 IL0 필드를 타깃 Initiative 기준으로 갱신. */
    private void moveMeasureToInitiative(NodeMeasure measure, InitiativeContextDto target, String updId) {
        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(target.getInitiativeId());
        command.setName(measure.getName());
        command.setLegalEntityCode(measure.getMeasureLegalEntityCode());
        command.setCostCenterCode(measure.getMeasureCostCenterCode());
        command.setMeasureOwnerId(measure.getMeasureOwnerId());
        command.setPmoId(measure.getPmoId());
        command.setModuleLeaderId(measure.getModuleLeaderId());
        command.setModuleControllerId(measure.getModuleControllerId());
        command.setBoardCoachId(measure.getBoardCoachId());
        command.setStartYear(measure.getStartYear());
        command.setEndYear(measure.getEndYear());
        command.setMeasureTypeCode(measure.getMeasureTypeCode());
        command.setCurrencyCode(measure.getCurrencyCode() != null ? measure.getCurrencyCode() : "KRW");
        nodeMeasureCommandPort.updateTemporaryForIL0(measure.getId(), command, updId);
        log.debug("[MassUpload] measure moved to initiative measureId={} initiativeId={}", measure.getId(), target.getInitiativeId());
    }

    /** appliedItems에서 해당 키의 trackingId 반환. 기존 Measure면 값 있음, 신규면 null. */
    private String resolveTrackingIdForKey(String key, MassUploadValidationResult validationResult) {
        for (MassUploadAppliedItemDto item : validationResult.getAppliedItems()) {
            if (!MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(item.getSheet())) {
                continue;
            }
            String k = item.getTrackingId() != null && !item.getTrackingId().isBlank()
                    ? item.getTrackingId()
                    : item.getMappingCode();
            if (key.equals(k)) {
                return item.getTrackingId();
            }
        }
        return null;
    }

    /**
     * 기존 Measure 수정. 엑셀 행 기준으로 name, year, measureType, legalEntity, costCenter, measureOwner, currency 등 IL0 필드 반영.
     * <p>검증 단계에서 레벨 상향(예: IL1→IL2)이 허용된 경우, 여기서 실제로 레벨을 상향하여 이후 Task/Potential 적용이
     * 레벨·Status 제약(TaskExecutionSaveService 등)에 걸리지 않도록 한다.</p>
     * Initiative는 prepareTreeAndMeasures에서 이미 이동했을 수 있으므로 여기서는 measure 기준 유지.
     */
    private void applyMeasureUpdate(Long nodeBusinessId, String trackingId, MeasureTaskPotentialDto dto, String updId,
                                    ApplyContext ctx) {
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return;
        }
        NodeMeasure measure = measureOpt.get();
        MeasureUploadRowDto row = dto.getMeasureRow();
        Integer startYear = parseYear(cell(row, MassUploadHeader.START_YEAR));
        Integer endYear = parseYear(cell(row, MassUploadHeader.END_YEAR));
        String name = cell(row, MassUploadHeader.MEASURE_NAME);
        String measureTypeCode = resolveCodeFromMap(cell(row, MassUploadHeader.MEASURE_TYPE), ctx.getMeasureTypeNameEnToCode());
        String legalEntityCode = resolveCodeFromMap(cell(row, MassUploadHeader.LEGAL_ENTITY), ctx.getLegalEntityNameEnToCode());
        String costCenterCode = resolveCodeFromMap(cellCostCenterOrDepartment(row), ctx.getCostCenterNameEnToCode());
        Long measureOwnerId = resolveMeasureOwnerId(cell(row, MassUploadHeader.MEASURE_OWNER));
        String currencyCode = MassUploadCurrencyResolver.toCurrencyCode(cell(row, MassUploadHeader.CURRENCY));

        // IL1/IL2 단계에서 시트에 값이 없으면 기본 코드 적용
        String levelCode = measure.getMeasureLevelCode();
        boolean useDefaults = MeasureLevelCode.IL1.getCode().equals(levelCode) || MeasureLevelCode.IL2.getCode().equals(levelCode);
        if (useDefaults) {
            if (legalEntityCode == null || legalEntityCode.isBlank()) {
                legalEntityCode = LegalEntityCode.NOT_APPLIED.getCode();
            }
            if (costCenterCode == null || costCenterCode.isBlank()) {
                costCenterCode = CostCenterCode.NOT_APPLIED.getCode();
            }
        }

        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(measure.getNodeInitiativeId());
        command.setName(name != null && !name.isBlank() ? name : measure.getName());
        command.setLegalEntityCode(legalEntityCode != null ? legalEntityCode : measure.getMeasureLegalEntityCode());
        command.setCostCenterCode(costCenterCode != null ? costCenterCode : measure.getMeasureCostCenterCode());
        command.setMeasureOwnerId(measureOwnerId != null ? measureOwnerId : measure.getMeasureOwnerId());
        command.setPmoId(measure.getPmoId());
        command.setModuleLeaderId(measure.getModuleLeaderId());
        command.setModuleControllerId(measure.getModuleControllerId());
        command.setBoardCoachId(measure.getBoardCoachId());
        command.setStartYear(startYear != null ? startYear : measure.getStartYear());
        command.setEndYear(endYear != null ? endYear : measure.getEndYear());
        command.setMeasureTypeCode(measureTypeCode != null ? measureTypeCode : measure.getMeasureTypeCode());
        command.setCurrencyCode(currencyCode != null ? currencyCode : measure.getCurrencyCode());

        nodeMeasureCommandPort.updateTemporaryForIL0(measure.getId(), command, updId);

        // 검증 단계에서 레벨 상향이 허용되었는지 여부를 시트 Implementation Level 기준으로 판단하여,
        // 실제 DB 레벨을 상향(예: IL1→IL2)한다. 이후 Task/Plan 저장 UseCase(TaskExecutionSaveService)는
        // IL2 + START 상태만 허용하므로, 여기서 해당 조건을 만족시키도록 맞춘다.
        String requestedLevelRaw = cell(row, MassUploadHeader.MEASURE_LEVEL);
        MeasureLevelCode requestedLevel = null;
        if (requestedLevelRaw != null && !requestedLevelRaw.isBlank()) {
            String v = requestedLevelRaw.trim();
            try {
                requestedLevel = MeasureLevelCode.fromCode(v);
            } catch (Exception ignored) {
                try {
                    requestedLevel = MeasureLevelCode.valueOf(v);
                } catch (Exception ignored2) {
                    requestedLevel = null;
                }
            }
        }
        MeasureLevelCode currentLevel = null;
        try {
            if (levelCode != null && !levelCode.isBlank()) {
                currentLevel = MeasureLevelCode.fromCode(levelCode);
            }
        } catch (Exception ignored) {
            currentLevel = null;
        }
        if (requestedLevel != null && currentLevel != null && requestedLevel.ordinal() > currentLevel.ordinal()) {
            // Mass Upload에서 허용된 범위(IL1/IL2) 내에서만 상향. 그 외(IL3/IL4)는 검증 단계에서 이미 컷.
            if (requestedLevel == MeasureLevelCode.IL1 || requestedLevel == MeasureLevelCode.IL2) {
                log.info("[MassUpload] level up via mass upload | measureId={} trackingId={} from={} to={}", measure.getId(), trackingId, currentLevel.getCode(), requestedLevel.getCode());
                measureLevelUpRequestUseCase.requestLevelUp(measure.getId(), requestedLevel.getCode());
            }
        }

        // 레벨·Status 제약에 맞게 Status를 보정
        enforceMeasureStatusByLevel(measure);
        log.debug("[MassUpload] measure updated trackingId={}", trackingId);
    }

    /**
     * Measure status 레벨별 제한 적용.
     * <ul>
     *   <li>IL0: Not Started(Ready)만 허용.</li>
     *   <li>IL4가 아니면 Completed는 허용하지 않고 START로 되돌림.</li>
     * </ul>
     */
    private void enforceMeasureStatusByLevel(NodeMeasure measure) {
        if (measure == null) {
            return;
        }
        String levelCode = measure.getMeasureLevelCode();
        String statusCode = measure.getMeasureStatusCode();

        if (MeasureLevelCode.IL0.getCode().equals(levelCode)) {
            if (!ComMeasureStatusCode.Ready.getCode().equals(statusCode)) {
                measureStatusPort.updateMeasureStatusCode(measure.getId(), ComMeasureStatusCode.Ready.getCode());
            }
            return;
        }
        if (!MeasureLevelCode.IL4.getCode().equals(levelCode) && ComMeasureStatusCode.COMPLETED.getCode().equals(statusCode)) {
            measureStatusPort.updateMeasureStatusCode(measure.getId(), ComMeasureStatusCode.START.getCode());
        }
    }

    /**
     * 신규 Measure 생성. 타깃 Initiative는 ctx.getTargetContext(key)(prepareTreeAndMeasures에서 채움), 없으면 Temp fallback.
     * 생성 후 IL0 필드(year, measureType, legalEntity 등) 반영, 이어서 IL1 필드(description, assumption, frequency 등) 반영.
     */
    private String applyMeasureCreate(Long nodeBusinessId, String key, MeasureTaskPotentialDto dto, String updId,
                                      ApplyContext ctx) {
        MeasureUploadRowDto row = dto.getMeasureRow();
        String name = cell(row, MassUploadHeader.MEASURE_NAME);
        if (name == null || name.isBlank()) {
            log.warn("[MassUpload] create skipped | key={} Measure Name empty", key);
            return null;
        }
        String measureOwnerRaw = cell(row, MassUploadHeader.MEASURE_OWNER);
        Long measureOwnerId = resolveMeasureOwnerId(measureOwnerRaw);
        if (measureOwnerId == null) {
            log.warn("[MassUpload] create skipped | key={} Measure Owner invalid raw='{}'", key, measureOwnerRaw);
            return null;
        }

        // 엑셀 Module/WS/Project/Initiative로 확정된 타깃 사용, 없으면 Temp Initiative fallback
        TargetInitiativeWithStaffing target = ctx.getTargetContext(key);
        InitiativeContextDto initiativeContext;
        if (target != null) {
            initiativeContext = target.getInitiativeContext();
        } else {
            initiativeContext = tempInitiativeContextQueryUseCase.getTempContext(nodeBusinessId);
        }
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setName(name.trim());
        request.setBusinessId(nodeBusinessId);
        request.setMeasureOwnerId(measureOwnerId);
        request.setModuleId(initiativeContext.getModuleId());
        request.setWorkstreamId(initiativeContext.getWorkstreamId());
        request.setProjectId(initiativeContext.getProjectId());
        request.setInitiativeId(initiativeContext.getInitiativeId());
        request.setDescription(cell(row, MassUploadHeader.DESCRIPTION));
        request.setCurrency(MassUploadCurrencyResolver.toCurrencyCode(cell(row, MassUploadHeader.CURRENCY)));
        if (target != null && target.hasStaffing()) {
            request.setPmoId(target.getPmoId());
            request.setModuleLeaderId(target.getModuleLeaderId());
            request.setModuleControllerId(target.getModuleControllerId());
            request.setBoardCoachId(target.getBoardCoachId());
        }

        log.info("[MassUpload] creating measure | key={} name={} initiativeId={} measureOwnerId={} businessId={}",
                key, request.getName(), request.getInitiativeId(), request.getMeasureOwnerId(), request.getBusinessId());
        Long nodeMeasureId = nodeMeasureCommandUseCase.create(request);
        Optional<NodeMeasure> created = nodeMeasureQueryPort.findById(nodeMeasureId);
        if (created.isEmpty()) {
            return null;
        }
        NodeMeasure measure = created.get();
        String newTrackingId = measure.getTrackingId();

        // 직후 엑셀 파싱값으로 IL0 필드 반영 (신규 생성은 IL1까지 반영하므로 시트에 없으면 IL1/IL2 기본값 적용)
        Integer startYear = parseYear(cell(row, MassUploadHeader.START_YEAR));
        Integer endYear = parseYear(cell(row, MassUploadHeader.END_YEAR));
        String measureTypeCode = resolveCodeFromMap(cell(row, MassUploadHeader.MEASURE_TYPE), ctx.getMeasureTypeNameEnToCode());
        String legalEntityCode = resolveCodeFromMap(cell(row, MassUploadHeader.LEGAL_ENTITY), ctx.getLegalEntityNameEnToCode());
        String costCenterCode = resolveCodeFromMap(cellCostCenterOrDepartment(row), ctx.getCostCenterNameEnToCode());
        String currencyCode = MassUploadCurrencyResolver.toCurrencyCode(cell(row, MassUploadHeader.CURRENCY));
        if (legalEntityCode == null || legalEntityCode.isBlank()) {
            legalEntityCode = LegalEntityCode.NOT_APPLIED.getCode();
        }
        if (costCenterCode == null || costCenterCode.isBlank()) {
            costCenterCode = CostCenterCode.NOT_APPLIED.getCode();
        }

        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(measure.getNodeInitiativeId());
        command.setName(measure.getName());
        command.setLegalEntityCode(legalEntityCode);
        command.setCostCenterCode(costCenterCode);
        command.setMeasureOwnerId(measure.getMeasureOwnerId());
        command.setPmoId(measure.getPmoId());
        command.setModuleLeaderId(measure.getModuleLeaderId());
        command.setModuleControllerId(measure.getModuleControllerId());
        command.setBoardCoachId(measure.getBoardCoachId());
        command.setStartYear(startYear);
        command.setEndYear(endYear);
        command.setMeasureTypeCode(measureTypeCode);
        command.setCurrencyCode(currencyCode != null ? currencyCode : "KRW");
        nodeMeasureCommandPort.updateTemporaryForIL0(measure.getId(), command, updId);

        // IL1 필드 반영
        String description = cell(row, MassUploadHeader.DESCRIPTION);
        String assumptionOfMeasure = cell(row, MassUploadHeader.ASSUMPTION);
        String measureFrequencyCode = resolveCodeFromMap(cell(row, MassUploadHeader.FREQUENCY), ctx.getFrequencyNameEnToCode());
        String measureCustomizedCode = resolveCodeFromMap(cell(row, MassUploadHeader.CUSTOMIZED), ctx.getCustomizedNameToCode());
        String ohAccountRaw = cell(row, MassUploadHeader.OH_ACCOUNT);
        String measureAccountCode = resolveOhAccountCode(ohAccountRaw, ctx.getOhAccountValidCodes(), ctx.getOhAccountNameEnToCode());
        nodeMeasureCommandPort.updateTemporaryForIL1(measure.getId(), measureCustomizedCode, measureFrequencyCode, measureAccountCode, description, assumptionOfMeasure, currencyCode != null ? currencyCode : "KRW", updId);

        enforceMeasureStatusByLevel(measure);

        log.debug("[MassUpload] measure created key={} trackingId={}", key, newTrackingId);
        return newTrackingId;
    }

    /** OH Account 셀 값 → code (코드 그대로이거나 name_en → code). */
    private static String resolveOhAccountCode(String cellValue, Set<String> ohAccountValidCodes, Map<String, String> ohAccountNameEnToCode) {
        if (cellValue == null || cellValue.isBlank()) {
            return null;
        }
        String trimmed = cellValue.trim();
        if (ohAccountValidCodes != null && ohAccountValidCodes.contains(trimmed)) {
            return trimmed;
        }
        return ohAccountNameEnToCode != null ? ohAccountNameEnToCode.get(trimmed.toLowerCase()) : null;
    }

    /**
     * Task 시트 행 적용. IL1일 때는 Act/FC(Start, End)는 반영하지 않고 Plan(Plan Start, Plan End)만 반영.
     */
    private void applyTaskRows(Long nodeBusinessId, String trackingId, String measureLevelCode, MeasureTaskPotentialDto dto, Map<String, String> taskStatusNameEnToCode) {
        if (dto.getTaskRows() == null || dto.getTaskRows().isEmpty()) {
            return;
        }
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return;
        }
        Long nodeMeasureId = measureOpt.get().getId();
        boolean il1OnlyPlan = MeasureLevelCode.IL1.getCode().equals(measureLevelCode);

        List<SaveTaskExecutionItemRequest> items = new ArrayList<>();
        for (TaskUploadRowDto row : dto.getTaskRows()) {
            Integer taskTrackingId = parseInteger(cellTask(row, MassUploadHeader.TASK_TRACKING_ID));
            if (taskTrackingId == null) {
                continue;
            }
            Optional<MeasureTask> existing = measureTaskQueryPort.findActiveByNodeMeasureIdAndTrackingId(nodeMeasureId, taskTrackingId);
            SaveTaskExecutionItemRequest item = new SaveTaskExecutionItemRequest();
            item.setId(existing.map(MeasureTask::getId).orElse(null));
            item.setAction(cellTask(row, MassUploadHeader.ACTION));
            item.setRemarks(cellTask(row, MassUploadHeader.REMARKS));
            // Plan 단계 태스크는 상태를 항상 STARTED로 고정 (시트 Task Status는 무시)
            item.setTaskStatusCode(ComTaskStatusCode.STARTED.getCode());
            if (il1OnlyPlan) {
                // IL1: Act/FC 데이터 반영 안 함. Plan 일자만 사용.
                item.setActFcStartDate(parseLocalDate(cellTask(row, MassUploadHeader.PLAN_START)));
                item.setActFcEndDate(parseLocalDate(cellTask(row, MassUploadHeader.PLAN_END)));
            } else {
                item.setActFcStartDate(parseLocalDate(cellTask(row, MassUploadHeader.START)));
                item.setActFcEndDate(parseLocalDate(cellTask(row, MassUploadHeader.END)));
                if (item.getActFcStartDate() == null) {
                    item.setActFcStartDate(parseLocalDate(cellTask(row, MassUploadHeader.PLAN_START)));
                }
                if (item.getActFcEndDate() == null) {
                    item.setActFcEndDate(parseLocalDate(cellTask(row, MassUploadHeader.PLAN_END)));
                }
            }
            items.add(item);
        }
        if (items.isEmpty()) {
            return;
        }
        SaveTaskExecutionRequest request = new SaveTaskExecutionRequest();
        request.setNodeMeasureId(nodeMeasureId);
        request.setTasks(items);
        log.info("[MassUpload] saving tasks | trackingId={} nodeMeasureId={} taskCount={}", trackingId, nodeMeasureId, items.size());
        taskExecutionSaveUseCase.saveTasks(request);
        log.debug("[MassUpload] tasks saved trackingId={} count={}", trackingId, items.size());
    }

    /**
     * Potential 시트 행 적용. IL1일 때는 Act/FC 금액은 반영하지 않고 Plan 컬럼만 합산.
     */
    private void applyPotentialRows(Long nodeBusinessId, String trackingId, NodeMeasure measure, MeasureTaskPotentialDto dto, Map<String, MeasureAccount> accountByNameEn) {
        if (dto.getPotentialRows() == null || dto.getPotentialRows().isEmpty()) {
            return;
        }
        Long nodeMeasureId = measure.getId();
        Integer startYear = measure.getStartYear();
        Integer endYear = measure.getEndYear();
        if (startYear == null || endYear == null) {
            return;
        }
        boolean il1OnlyPlan = MeasureLevelCode.IL1.getCode().equals(measure.getMeasureLevelCode());

        // 기존 Potential을 계정(code/name) 기준으로 재사용하기 위해 한 번만 조회
        List<MeasurePotential> existingPotentials = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);

        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            String account2 = cellPotential(row, MassUploadHeader.ACCOUNT2);
            MeasureAccount account = account2 != null && !account2.isBlank()
                    ? accountByNameEn.get(account2.trim().toLowerCase())
                    : null;
            final String accountCode;
            final String accountName;
            if (account != null && account.getCode() != null && !account.getCode().isBlank()) {
                String code = account.getCode().trim();
                if (MeasureAccountExcludedFromManagement.OTHERS_KPIS.getCode().equals(code)
                        || MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode().equals(code)) {
                    // Others(KPIs) 계층: AC0052 코드 + 시트 Account2 텍스트를 이름으로 사용
                    accountCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
                    accountName = account2 != null && !account2.isBlank() ? account2.trim() : null;
                } else {
                    // 일반 계정: lookup 결과 코드/이름만 사용 (시트 Account2 텍스트는 name에 직접 사용하지 않음)
                    accountCode = code;
                    accountName = account.getName();
                }
            } else {
                accountCode = null;
                accountName = null;
            }
            if (accountCode == null) {
                continue;
            }

            Optional<MeasurePotential> potentialOpt = existingPotentials.stream()
                    .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                            && ((accountName == null && p.getMeasureAccountName() == null)
                            || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                    .findFirst();
            List<MeasurePotentialDetail> existingDetails = potentialOpt
                    .map(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()))
                    .orElse(List.of());

            // Potential 시트 금액 단위: KRW(백만원)=1→100만원, USD/EUR(1,000)=1→1,000. 배수 적용해 저장.
            BigDecimal amountMultiplier = MassUploadCurrencyResolver.getPotentialAmountMultiplier(
                    measure.getCurrencyCode() != null ? measure.getCurrencyCode() : "KRW");

            for (int year = startYear; year <= endYear; year++) {
                final int yearVal = year;
                // totalAmount: 연도 컬럼 있으면 사용, 없으면 월별 컬럼 합산. IL1일 때는 Plan 컬럼만 합산(Act/FC 제외).
                BigDecimal totalAmount = row.getCells() != null
                        ? sumYearAmountFromCells(row.getCells(), year, il1OnlyPlan)
                        : BigDecimal.ZERO;
                if (totalAmount == null) {
                    totalAmount = BigDecimal.ZERO;
                }
                totalAmount = totalAmount.multiply(amountMultiplier);
                SavePotentialExecutionItemRequest item = new SavePotentialExecutionItemRequest();
                item.setMeasureAccountCode(accountCode);
                item.setMeasureAccountName(accountName);
                item.setYear(yearVal);
                item.setTotalAmount(totalAmount);
                if (potentialOpt.isPresent()) {
                    item.setId(potentialOpt.get().getId());
                    existingDetails.stream()
                            .filter(d -> d.getYear() != null && d.getYear().equals(yearVal))
                            .findFirst()
                            .ifPresent(d -> item.setDetailId(d.getId()));
                } else {
                    item.setId(null);
                }
                item.setAmountJan(null);
                item.setAmountFeb(null);
                item.setAmountMar(null);
                item.setAmountApr(null);
                item.setAmountMay(null);
                item.setAmountJun(null);
                item.setAmountJul(null);
                item.setAmountAug(null);
                item.setAmountSep(null);
                item.setAmountOct(null);
                item.setAmountNov(null);
                item.setAmountDec(null);

                SavePotentialExecutionRequest req = new SavePotentialExecutionRequest();
                req.setNodeMeasureId(nodeMeasureId);
                req.setPotentials(List.of(item));
                log.debug("[MassUpload] saving potential | trackingId={} nodeMeasureId={} accountCode={} year={}", trackingId, nodeMeasureId, accountCode, yearVal);
                potentialExecutionSaveUseCase.savePotentials(req);
                if (potentialOpt.isEmpty()) {
                    Optional<MeasurePotential> created = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId).stream()
                            .filter(p -> accountCode.equals(p.getMeasureAccountCode())
                                    && ((accountName == null && p.getMeasureAccountName() == null)
                                    || (accountName != null && accountName.equals(p.getMeasureAccountName()))))
                            .filter(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()).stream()
                                    .anyMatch(d -> d.getYear() != null && d.getYear().equals(yearVal)))
                            .findFirst();
                    if (created.isPresent()) {
                        potentialOpt = created;
                        existingPotentials.add(created.get());
                        existingDetails = measurePotentialDetailQueryPort.findByMeasurePotentialId(created.get().getId());
                    }
                }
            }
        }
        log.debug("[MassUpload] potentials saved trackingId={} rows={}", trackingId, dto.getPotentialRows().size());
    }

    /** Lookup 맵에서 엑셀 셀값(영문명 등)으로 code 반환. 대소문자 무시. */
    private static String resolveCodeFromMap(String cellValue, Map<String, String> nameEnToCode) {
        if (cellValue == null || cellValue.isBlank() || nameEnToCode == null) {
            return null;
        }
        return nameEnToCode.get(cellValue.trim().toLowerCase());
    }

    /** Measure Owner 셀 값 → userId. 숫자면 그대로, 아니면 이메일로 사용자 조회. */
    private Long resolveMeasureOwnerId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        Long byId = parseLong(trimmed);
        if (byId != null) {
            return byId;
        }
        return userQueryPort.findByEmail(trimmed)
                .map(User::getId)
                .orElse(null);
    }

    /** Measure Type lookup → name_en → code 맵 (Apply 시 한 번만 구성). */
    private Map<String, String> buildMeasureTypeNameEnToCodeMap(Long nodeBusinessId) {
        List<MeasureType> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureType(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureType();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureType e : list) {
            if (e.getNameEn() != null && !e.getNameEn().isBlank()) {
                map.put(e.getNameEn().trim().toLowerCase(), e.getCode());
            }
        }
        return map;
    }

    /** Measure Account lookup → name_en → entity 맵 (Potential Account2 매칭). */
    private Map<String, MeasureAccount> buildAccountByNameEnMap(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        return list.stream()
                .filter(e -> e.getNameEn() != null && !e.getNameEn().isBlank())
                .collect(Collectors.toMap(e -> e.getNameEn().trim().toLowerCase(), e -> e, (a, b) -> a, LinkedHashMap::new));
    }

    /** Frequency lookup → name_en → code. */
    private Map<String, String> buildFrequencyNameEnToCodeMap(Long nodeBusinessId) {
        List<MeasureFrequency> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureFrequency(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureFrequency();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureFrequency e : list) {
            if (e.getNameEn() != null && !e.getNameEn().isBlank()) {
                map.put(e.getNameEn().trim().toLowerCase(), e.getCode());
            }
        }
        return map;
    }

    /** Customized lookup → name → code (nameEn 없음, name으로 매칭). */
    private Map<String, String> buildCustomizedNameToCodeMap(Long nodeBusinessId) {
        List<MeasureCustomized> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureCustomized(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureCustomized();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureCustomized e : list) {
            if (e.getName() != null && !e.getName().isBlank()) {
                map.put(e.getName().trim().toLowerCase(), e.getCode());
            }
        }
        return map;
    }

    /** OH Account 유효 코드 Set (level 2, AC0052 제외). */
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

    /** OH Account lookup → nameEn → code (level 2, AC0052 제외). */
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

    private static String cell(MeasureUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /** Measure 행에서 Cost Center 또는 Department 컬럼 값 (둘 중 하나만 사용 가능). */
    private static String cellCostCenterOrDepartment(MeasureUploadRowDto row) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        return MassUploadCellUtil.getCellValueByHeaderFirstOf(row.getCells(), MassUploadHeader.COST_CENTER, MassUploadHeader.DEPARTMENT);
    }

    /** Task 시트 행에서 헤더명으로 셀 값 조회. */
    private static String cellTask(TaskUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /** Potential 시트 행에서 헤더명으로 셀 값 조회. */
    private static String cellPotential(PotentialUploadRowDto row, String col) {
        if (row == null || row.getCells() == null) {
            return null;
        }
        String v = MassUploadCellUtil.getCellValueByHeader(row.getCells(), col);
        return (v != null && !v.isBlank()) ? v.trim() : null;
    }

    /** 연도 파싱. "2026" 또는 "Y2026" 형식. Y 접두어 제거 후 4자리 숫자만 사용. */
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

    private static Integer parseInteger(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Long parseLong(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate parseLocalDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static BigDecimal parseBigDecimal(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Potential 행에서 해당 연도 금액 계산. 연도 단일 컬럼("2024")이 있으면 사용, 없으면 해당 연도 월별(202401 등) 합산.
     *
     * @param planOnly true면 "(Plan)" 포함 컬럼만 합산 (IL1 시 Act/FC 제외)
     */
    private static BigDecimal sumYearAmountFromCells(Map<String, String> cells, int year, boolean planOnly) {
        if (cells == null || cells.isEmpty()) {
            return null;
        }
        String yearStr = String.valueOf(year);
        String direct = MassUploadCellUtil.getCellValueByHeader(cells, yearStr);
        if (direct != null && !direct.isBlank()) {
            BigDecimal v = parseBigDecimal(direct);
            return v != null ? v : BigDecimal.ZERO;
        }
        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<String, String> e : cells.entrySet()) {
            String key = e.getKey() != null ? e.getKey().trim() : "";
            if (planOnly && !key.toLowerCase().contains("(plan)")) {
                continue;
            }
            if (key.length() >= 6 && key.substring(0, 6).matches("\\d{6}")) {
                int y = Integer.parseInt(key.substring(0, 4));
                if (y == year) {
                    BigDecimal v = parseBigDecimal(e.getValue());
                    if (v != null) {
                        sum = sum.add(v);
                    }
                }
            }
        }
        return sum;
    }
}
