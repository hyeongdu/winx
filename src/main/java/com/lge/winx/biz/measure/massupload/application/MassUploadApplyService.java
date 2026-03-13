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
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureStatusPort;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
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
 * <p>순서: Measure(수정/신규) → Task → Potential. 신규 Measure의 mappingCode→trackingId는 반환하여 응답에 반영.</p>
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

    /**
     * 검증 결과의 applied 건만 순서대로 적용.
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
            return MassUploadApplyResult.builder().mappingCodeToTrackingId(mappingCodeToTrackingId).build();
        }

        // 첫 번째 적용 행 data 전부 로그 (Year 등 미반영 원인 확인용)
        boolean firstRowLogged = false;

        String updId = ContextInfoUtil.getContextMemberNoToString();
        if (updId == null || updId.isBlank()) {
            updId = "mass-upload";
        }

        ApplyContext ctx = buildApplyContext(nodeBusinessId, map, validationResult);
        prepareTreeAndMeasures(nodeBusinessId, map, validationResult, ctx, updId);

        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            if (!appliedKeys.contains(key)) {
                continue;
            }
            MeasureTaskPotentialDto dto = entry.getValue();
            if (dto.getMeasureRow() == null) {
                continue;
            }

            // 첫 번째 적용 행: data 전체 + 파싱값 로그 (Year 등 미반영 원인 확인)
            if (!firstRowLogged) {
                MeasureUploadRowDto row = dto.getMeasureRow();
                String startYearCell = cell(row, MassUploadHeader.START_YEAR);
                String endYearCell = cell(row, MassUploadHeader.END_YEAR);
                log.info("[MassUpload] first applied row data | key={} | cells={}", key, row.getCells());
                log.info("[MassUpload] first row parsed | startYearRaw={} endYearRaw={} startYear={} endYear={} | measureType={} legalEntity={} costCenter={} descriptionPresent={} ohAccount={}",
                        startYearCell, endYearCell, parseYear(startYearCell), parseYear(endYearCell),
                        cell(row, MassUploadHeader.MEASURE_TYPE), cell(row, MassUploadHeader.LEGAL_ENTITY), cell(row, MassUploadHeader.COST_CENTER),
                        cell(row, MassUploadHeader.DESCRIPTION) != null, cell(row, MassUploadHeader.OH_ACCOUNT));
                firstRowLogged = true;
            }

            String trackingId = resolveTrackingIdForKey(key, validationResult);
            if (trackingId != null && !trackingId.isBlank()) {
                applyMeasureUpdate(nodeBusinessId, trackingId, dto, updId, ctx);
            } else {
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
                // Task / Potential은 IL1 단계 이상에서만 적용 (IL0에서는 스킵)
                Optional<NodeMeasure> measureForLevel = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(effectiveTrackingId, nodeBusinessId);
                if (measureForLevel.isPresent() && !MeasureLevelCode.IL0.getCode().equals(measureForLevel.get().getMeasureLevelCode())) {
                    applyTaskRows(nodeBusinessId, effectiveTrackingId, measureForLevel.get().getMeasureLevelCode(), dto, ctx.getTaskStatusNameEnToCode());
                    applyPotentialRows(nodeBusinessId, effectiveTrackingId, measureForLevel.get(), dto, ctx.getAccountByNameEn());
                }
            }
        }

        return MassUploadApplyResult.builder().mappingCodeToTrackingId(mappingCodeToTrackingId).build();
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
     * 적용 대상 키마다 엑셀 Module/Workstream/Project/Initiative 기준으로 트리 확정·Measure 이동 후, 키별 타깃 Initiative를 ctx에 저장.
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
            InitiativeContextDto target = resolveOrCreateInitiativePath(nodeBusinessId, ctx, module,
                    cell(row, MassUploadHeader.WORKSTREAM),
                    cell(row, MassUploadHeader.PROJECT),
                    cell(row, MassUploadHeader.INITIATIVE));
            if (target != null) {
                ctx.putTargetContext(key, target);
            }
            String trackingId = resolveTrackingIdForKey(key, validationResult);
            if (trackingId != null && !trackingId.isBlank()) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
                if (measureOpt.isPresent() && target != null
                        && !java.util.Objects.equals(measureOpt.get().getNodeInitiativeId(), target.getInitiativeId())) {
                    moveMeasureToInitiative(measureOpt.get(), target, updId);
                }
            }
        }
    }

    /**
     * Workstream/Project/Initiative 이름으로 찾거나 없으면 생성 후, InitiativeContextDto 반환.
     * Workstream 또는 Initiative 이름이 없으면 null.
     */
    private InitiativeContextDto resolveOrCreateInitiativePath(Long nodeBusinessId, ApplyContext ctx, NodeModule module,
                                                              String workstreamName, String projectName, String initiativeName) {
        if ((workstreamName == null || workstreamName.isBlank()) || (initiativeName == null || initiativeName.isBlank())) {
            return null;
        }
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
                    .orElseThrow(() -> new IllegalStateException("Workstream not found after create: id=" + res.getId()));
            ctx.getWorkstreamByKey().put(wsKey, workstream);
        }
        Long workstreamId = workstream.getId();
        Long projectId = null;
        NodeProject project = null;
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
                        .orElseThrow(() -> new IllegalStateException("Project not found after create: id=" + res.getId()));
                ctx.getProjectByKey().put(prjKey, project);
            }
            projectId = project.getId();
        }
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
                        .orElseThrow(() -> new IllegalStateException("Initiative not found after create: id=" + res.getId()));
                ctx.getInitiativeByProjectKey().put(iniKey, initiative);
            }
        } else {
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
                        .orElseThrow(() -> new IllegalStateException("Initiative not found after create: id=" + res.getId()));
                ctx.getInitiativeByWorkstreamKey().put(iniKey, initiative);
            }
        }
        return new InitiativeContextDto(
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
    }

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
        String costCenterCode = resolveCodeFromMap(cell(row, MassUploadHeader.COST_CENTER), ctx.getCostCenterNameEnToCode());
        Long measureOwnerId = resolveMeasureOwnerId(cell(row, MassUploadHeader.MEASURE_OWNER));
        String currencyCode = MassUploadCurrencyResolver.toCurrencyCode(cell(row, MassUploadHeader.CURRENCY));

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
        enforceMeasureStatusByLevel(measure);
        log.debug("[MassUpload] measure updated trackingId={}", trackingId);
    }

    /**
     * Measure status 레벨별 제한: IL0 = Not Started만 허용, IL4에서만 Completed 허용.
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

        InitiativeContextDto targetContext = ctx.getTargetContext(key);
        if (targetContext == null) {
            targetContext = tempInitiativeContextQueryUseCase.getTempContext(nodeBusinessId);
        }
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setName(name.trim());
        request.setBusinessId(nodeBusinessId);
        request.setMeasureOwnerId(measureOwnerId);
        request.setModuleId(targetContext.getModuleId());
        request.setWorkstreamId(targetContext.getWorkstreamId());
        request.setProjectId(targetContext.getProjectId());
        request.setInitiativeId(targetContext.getInitiativeId());
        request.setDescription(cell(row, MassUploadHeader.DESCRIPTION));
        request.setCurrency(MassUploadCurrencyResolver.toCurrencyCode(cell(row, MassUploadHeader.CURRENCY)));

        Long nodeMeasureId = nodeMeasureCommandUseCase.create(request);
        Optional<NodeMeasure> created = nodeMeasureQueryPort.findById(nodeMeasureId);
        if (created.isEmpty()) {
            return null;
        }
        NodeMeasure measure = created.get();
        String newTrackingId = measure.getTrackingId();

        // Create 직후 파싱한 값으로 IL0 필드 반영 (year, measureType, legalEntity, costCenter 등)
        Integer startYear = parseYear(cell(row, MassUploadHeader.START_YEAR));
        Integer endYear = parseYear(cell(row, MassUploadHeader.END_YEAR));
        String measureTypeCode = resolveCodeFromMap(cell(row, MassUploadHeader.MEASURE_TYPE), ctx.getMeasureTypeNameEnToCode());
        String legalEntityCode = resolveCodeFromMap(cell(row, MassUploadHeader.LEGAL_ENTITY), ctx.getLegalEntityNameEnToCode());
        String costCenterCode = resolveCodeFromMap(cell(row, MassUploadHeader.COST_CENTER), ctx.getCostCenterNameEnToCode());
        String currencyCode = MassUploadCurrencyResolver.toCurrencyCode(cell(row, MassUploadHeader.CURRENCY));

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

        // IL1 필드 반영 (description, assumption, OH account, frequency, customized)
        String description = cell(row, MassUploadHeader.DESCRIPTION);
        String assumptionOfMeasure = cell(row, MassUploadHeader.ASSUMPTION);
        String measureFrequencyCode = resolveCodeFromMap(cell(row, MassUploadHeader.FREQUENCY), ctx.getFrequencyNameEnToCode());
        String measureCustomizedCode = resolveCodeFromMap(cell(row, MassUploadHeader.CUSTOMIZED), ctx.getCustomizedNameToCode());
        String ohAccountRaw = cell(row, MassUploadHeader.OH_ACCOUNT);
        String measureAccountCode = resolveOhAccountCode(ohAccountRaw, ctx.getOhAccountValidCodes(), ctx.getOhAccountNameEnToCode());
        nodeMeasureCommandPort.updateTemporaryForIL1(measure.getId(), measureCustomizedCode, measureFrequencyCode, measureAccountCode, description, assumptionOfMeasure, currencyCode != null ? currencyCode : "KRW", updId);

        // 신규 생성은 IL0 → Not Started만 허용이므로 상태 강제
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
     * Task 적용. IL1일 때는 Act/FC 일자(Start, End)는 넣지 않고 Plan(Plan Start, Plan End)만 반영.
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
            item.setTaskStatusCode(resolveCodeFromMap(cellTask(row, MassUploadHeader.TASK_STATUS), taskStatusNameEnToCode));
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
        taskExecutionSaveUseCase.saveTasks(request);
        log.debug("[MassUpload] tasks saved trackingId={} count={}", trackingId, items.size());
    }

    /**
     * Potential 적용. IL1일 때는 Act/FC 금액은 넣지 않고 Plan 컬럼만 합산.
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

        for (PotentialUploadRowDto row : dto.getPotentialRows()) {
            Integer no = parseInteger(cellPotential(row, MassUploadHeader.POTENTIAL_NO));
            if (no == null) {
                continue;
            }
            String account2 = cellPotential(row, MassUploadHeader.ACCOUNT2);
            MeasureAccount account = account2 != null && !account2.isBlank()
                    ? accountByNameEn.get(account2.trim().toLowerCase())
                    : null;
            String accountCode = account != null ? account.getCode() : null;
            String accountName = account != null ? account.getName() : (account2 != null ? account2 : null);
            if (accountCode == null) {
                continue;
            }

            Optional<MeasurePotential> potentialOpt = measurePotentialQueryPort.findActiveByNodeMeasureIdAndTrackingId(nodeMeasureId, no);
            List<MeasurePotentialDetail> existingDetails = potentialOpt
                    .map(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()))
                    .orElse(List.of());

            for (int year = startYear; year <= endYear; year++) {
                final int yearVal = year;
                // totalAmount: 연도 컬럼 있으면 사용, 없으면 월별 컬럼 합산. IL1일 때는 Plan 컬럼만 합산(Act/FC 제외).
                BigDecimal totalAmount = row.getCells() != null
                        ? sumYearAmountFromCells(row.getCells(), year, il1OnlyPlan)
                        : BigDecimal.ZERO;
                if (totalAmount == null) {
                    totalAmount = BigDecimal.ZERO;
                }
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
                potentialExecutionSaveUseCase.savePotentials(req);
                if (potentialOpt.isEmpty()) {
                    Optional<MeasurePotential> created = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId).stream()
                            .filter(p -> accountCode.equals(p.getMeasureAccountCode()))
                            .filter(p -> measurePotentialDetailQueryPort.findByMeasurePotentialId(p.getId()).stream()
                                    .anyMatch(d -> d.getYear() != null && d.getYear().equals(yearVal)))
                            .findFirst();
                    if (created.isPresent()) {
                        potentialOpt = created;
                        existingDetails = measurePotentialDetailQueryPort.findByMeasurePotentialId(created.get().getId());
                    }
                }
            }
        }
        log.debug("[MassUpload] potentials saved trackingId={} rows={}", trackingId, dto.getPotentialRows().size());
    }

    /** list 한 번 조회 후 만든 name_en → code 맵에서 엑셀 영문 셀값으로 code 반환 (대소문자 무시). */
    private static String resolveCodeFromMap(String cellValue, Map<String, String> nameEnToCode) {
        if (cellValue == null || cellValue.isBlank() || nameEnToCode == null) {
            return null;
        }
        return nameEnToCode.get(cellValue.trim().toLowerCase());
    }

    /** Measure Owner 셀 값 → user id(Long). 숫자면 그대로, 아니면 이메일로 사용자 조회 후 id 반환. */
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

    /** Measure Type list 한 번 조회 후 name_en → code 맵 생성. */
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

    /** Measure Account list 한 번 조회 후 name_en → entity 맵 생성 (Potential Account2 매칭용). */
    private Map<String, MeasureAccount> buildAccountByNameEnMap(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        return list.stream()
                .filter(e -> e.getNameEn() != null && !e.getNameEn().isBlank())
                .collect(Collectors.toMap(e -> e.getNameEn().trim().toLowerCase(), e -> e, (a, b) -> a, LinkedHashMap::new));
    }

    /** Frequency name_en → code (Create 시 IL1 반영용). */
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

    /** Customized name → code (MeasureCustomized는 nameEn 없음, name으로 매칭). */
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

    /** OH Account nameEn → code (level 2, AC0052 제외). */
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

    /** 연도 파싱. "2026" 또는 "Y2026" 형식 지원 (Y 접두어 제거 후 뒤 4자리 사용) */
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
     * 해당 연도 금액 계산: 연도 단일 컬럼("2024")이 있으면 그 값을 쓰고, 없으면 해당 연도 월별 컬럼 합산.
     *
     * @param planOnly true면 헤더에 "(Plan)"이 포함된 컬럼만 합산 (IL1에서 Act/FC 제외)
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
