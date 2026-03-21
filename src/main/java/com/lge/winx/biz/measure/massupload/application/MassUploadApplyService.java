package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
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
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.application.apply.MassUploadApplyCellSupport;
import com.lge.winx.biz.measure.massupload.application.apply.MassUploadMeasureApplyService;
import com.lge.winx.biz.measure.massupload.application.apply.MassUploadPotentialApplyService;
import com.lge.winx.biz.measure.massupload.application.apply.MassUploadTaskApplyService;
import com.lge.winx.biz.measure.massupload.application.code.MassUploadInputCodeResolver;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadApplyResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TargetInitiativeWithStaffing;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static com.lge.winx.common.constants.SystemConstant.SYSTEM_ID;

/**
 * Mass Upload 적용 단계 (스펙 3). 검증 통과 건만 DB 반영.
 * Measure / Task / Potential 반영은 application.apply 패키지 컴포넌트에 위임한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadApplyService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeTreeQueryPort nodeTreeQueryPort;
    private final NodeCreateUseCase nodeCreateUseCase;
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;
    private final MassUploadInputCodeResolver massUploadInputCodeResolver;
    private final MassUploadMeasureApplyService massUploadMeasureApplyService;
    private final MassUploadTaskApplyService massUploadTaskApplyService;
    private final MassUploadPotentialApplyService massUploadPotentialApplyService;

    /**
     * 검증 결과의 applied 건만 순서대로 적용.
     */
    public MassUploadApplyResult apply(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                       MassUploadValidationResult validationResult) {
        Map<String, String> mappingCodeToTrackingId = new LinkedHashMap<>();
        Map<String, Long> groupKeyToNodeMeasureId = new LinkedHashMap<>();
        if (map == null || validationResult == null) {
            return MassUploadApplyResult.builder()
                    .mappingCodeToTrackingId(mappingCodeToTrackingId)
                    .groupKeyToNodeMeasureId(groupKeyToNodeMeasureId)
                    .build();
        }
        Set<String> appliedKeys = collectAppliedKeys(validationResult);
        if (appliedKeys.isEmpty()) {
            log.info("[MassUpload] apply skip (no applied keys) | nodeBusinessId={}", nodeBusinessId);
            return MassUploadApplyResult.builder()
                    .mappingCodeToTrackingId(mappingCodeToTrackingId)
                    .groupKeyToNodeMeasureId(groupKeyToNodeMeasureId)
                    .build();
        }

        log.info("[MassUpload] apply start | nodeBusinessId={} appliedKeysCount={} keys={}", nodeBusinessId, appliedKeys.size(), appliedKeys);
        String updId = resolveUpdId();
        log.debug("[MassUpload] building apply context | nodeBusinessId={}", nodeBusinessId);
        ApplyContext ctx = buildApplyContext(nodeBusinessId, map, validationResult);
        log.debug("[MassUpload] preparing tree and measures | nodeBusinessId={}", nodeBusinessId);
        prepareTreeAndMeasures(nodeBusinessId, map, validationResult, ctx, updId);
        log.debug("[MassUpload] applying measures/tasks/potentials loop | nodeBusinessId={}", nodeBusinessId);
        applyMeasuresTasksAndPotentials(nodeBusinessId, map, appliedKeys, validationResult, ctx, updId, mappingCodeToTrackingId, groupKeyToNodeMeasureId);
        log.info("[MassUpload] apply finished | nodeBusinessId={} newMeasureCount={}", nodeBusinessId, mappingCodeToTrackingId.size());

        return MassUploadApplyResult.builder()
                .mappingCodeToTrackingId(mappingCodeToTrackingId)
                .groupKeyToNodeMeasureId(groupKeyToNodeMeasureId)
                .build();
    }

    private static String resolveUpdId() {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        return (updId != null && !updId.isBlank()) ? updId : SYSTEM_ID;
    }

    private void applyMeasuresTasksAndPotentials(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                                 Set<String> appliedKeys, MassUploadValidationResult validationResult,
                                                 ApplyContext ctx, String updId, Map<String, String> mappingCodeToTrackingId,
                                                 Map<String, Long> groupKeyToNodeMeasureId) {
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
                massUploadMeasureApplyService.applyMeasureUpdate(nodeBusinessId, key, trackingId, dto, updId, ctx, groupKeyToNodeMeasureId);
            } else {
                log.debug("[MassUpload] applying measure create | key={}", key);
                String newTrackingId = massUploadMeasureApplyService.applyMeasureCreate(nodeBusinessId, key, dto, updId, ctx, groupKeyToNodeMeasureId);
                if (newTrackingId != null && dto.getMeasureRow() != null) {
                    String mappingCode = MassUploadApplyCellSupport.cell(dto.getMeasureRow(), MassUploadHeader.MAPPING_CODE);
                    if (mappingCode != null && !mappingCode.isBlank()) {
                        mappingCodeToTrackingId.put(mappingCode.trim(), newTrackingId);
                    }
                }
            }

            String effectiveTrackingId = trackingId != null && !trackingId.isBlank()
                    ? trackingId
                    : mappingCodeToTrackingId.get(MassUploadApplyCellSupport.cell(dto.getMeasureRow(), MassUploadHeader.MAPPING_CODE));
            if (effectiveTrackingId != null) {
                Optional<NodeMeasure> measureForLevel = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(effectiveTrackingId, nodeBusinessId);
                if (measureForLevel.isPresent() && !MeasureLevelCode.IL0.getCode().equals(measureForLevel.get().getMeasureLevelCode())) {
                    log.debug("[MassUpload] applying task/potential rows | key={} trackingId={} level={} taskRows={} potentialRows={}",
                            key, effectiveTrackingId, measureForLevel.get().getMeasureLevelCode(),
                            dto.getTaskRows() != null ? dto.getTaskRows().size() : 0,
                            dto.getPotentialRows() != null ? dto.getPotentialRows().size() : 0);
                    massUploadTaskApplyService.applyTaskRows(nodeBusinessId, effectiveTrackingId, measureForLevel.get().getMeasureLevelCode(), dto);
                    massUploadPotentialApplyService.applyPotentialRows(effectiveTrackingId, measureForLevel.get(), dto, ctx.getAccountByNameEn());
                }
            }
        }
    }

    private void logFirstAppliedRow(String key, MeasureUploadRowDto row) {
        String startYearCell = MassUploadApplyCellSupport.cell(row, MassUploadHeader.START_YEAR);
        String endYearCell = MassUploadApplyCellSupport.cell(row, MassUploadHeader.END_YEAR);
        log.info("[MassUpload] first applied row data | key={} | cells={}", key, row.getCells());
        log.info("[MassUpload] first row parsed | startYearRaw={} endYearRaw={} startYear={} endYear={} | measureType={} legalEntity={} costCenter={} descriptionPresent={} ohAccount={}",
                startYearCell, endYearCell, MassUploadApplyCellSupport.parseYear(startYearCell), MassUploadApplyCellSupport.parseYear(endYearCell),
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_TYPE), MassUploadApplyCellSupport.cell(row, MassUploadHeader.LEGAL_ENTITY), MassUploadApplyCellSupport.cellDepartment(row),
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.DESCRIPTION) != null, MassUploadApplyCellSupport.cell(row, MassUploadHeader.OH_ACCOUNT));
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

    private ApplyContext buildApplyContext(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                           MassUploadValidationResult validationResult) {
        ApplyContext ctx = new ApplyContext();
        ctx.setMeasureTypeNameEnToCode(buildMeasureTypeNameEnToCodeMap(nodeBusinessId));
        ctx.setLegalEntityNameEnToCode(comCodeQueryUseCase.getLegalEntityNameEnToCodeMap());
        ctx.setDepartmentNameEnToCode(massUploadInputCodeResolver.getDepartmentNameToCodeMap());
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

    private void prepareTreeAndMeasures(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                        MassUploadValidationResult validationResult, ApplyContext ctx, String updId) {
        Set<String> appliedKeys = collectAppliedKeys(validationResult);
        for (String key : appliedKeys) {
            MeasureTaskPotentialDto dto = map.get(key);
            if (dto == null || dto.getMeasureRow() == null) {
                continue;
            }
            MeasureUploadRowDto row = dto.getMeasureRow();
            String moduleName = MassUploadApplyCellSupport.cell(row, MassUploadHeader.MODULE);
            if (moduleName == null || moduleName.isBlank()) {
                continue;
            }
            NodeModule module = ctx.getModuleByName().get(moduleName.trim().toLowerCase());
            if (module == null) {
                continue;
            }
            TargetInitiativeWithStaffing target = resolveOrCreateInitiativePath(nodeBusinessId, ctx, module,
                    MassUploadApplyCellSupport.cell(row, MassUploadHeader.WORKSTREAM),
                    MassUploadApplyCellSupport.cell(row, MassUploadHeader.PROJECT),
                    MassUploadApplyCellSupport.cell(row, MassUploadHeader.INITIATIVE));
            if (target != null) {
                ctx.putTargetContext(key, target);
            }
            String trackingId = resolveTrackingIdForKey(key, validationResult);
            if (trackingId != null && !trackingId.isBlank()) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
                if (measureOpt.isPresent() && target != null
                        && !java.util.Objects.equals(measureOpt.get().getNodeInitiativeId(), target.getInitiativeContext().getInitiativeId())) {
                    moveMeasureToInitiative(measureOpt.get(), target, updId);
                }
            }
        }
    }

    private TargetInitiativeWithStaffing resolveOrCreateInitiativePath(Long nodeBusinessId, ApplyContext ctx, NodeModule module,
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

    private void moveMeasureToInitiative(NodeMeasure measure, TargetInitiativeWithStaffing target, String updId) {
        InitiativeContextDto t = target.getInitiativeContext();
        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(t.getInitiativeId());
        command.setName(measure.getName());
        command.setLegalEntityCode(measure.getMeasureLegalEntityCode());
        command.setCostCenterCode(measure.getMeasureCostCenterCode());
        command.setMeasureOwnerId(measure.getMeasureOwnerId());
        command.setPmoId(coalesce(target.getPmoId(), measure.getPmoId()));
        command.setModuleLeaderId(coalesce(target.getModuleLeaderId(), measure.getModuleLeaderId()));
        command.setModuleControllerId(coalesce(target.getModuleControllerId(), measure.getModuleControllerId()));
        command.setBoardCoachId(coalesce(target.getBoardCoachId(), measure.getBoardCoachId()));
        command.setStartYear(measure.getStartYear());
        command.setEndYear(measure.getEndYear());
        command.setMeasureTypeCode(measure.getMeasureTypeCode());
        command.setCurrencyCode(measure.getCurrencyCode() != null ? measure.getCurrencyCode() : "KRW");
        nodeMeasureCommandPort.updateTemporaryForIL0(measure.getId(), command, updId);
        log.debug("[MassUpload] measure moved to initiative measureId={} initiativeId={}", measure.getId(), t.getInitiativeId());
    }

    private static Long coalesce(Long preferred, Long fallback) {
        return preferred != null ? preferred : fallback;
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

    private Map<String, MeasureAccount> buildAccountByNameEnMap(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        return list.stream()
                .filter(e -> e.getNameEn() != null && !e.getNameEn().isBlank())
                .collect(Collectors.toMap(e -> e.getNameEn().trim().toLowerCase(), e -> e, (a, b) -> a, LinkedHashMap::new));
    }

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
}
