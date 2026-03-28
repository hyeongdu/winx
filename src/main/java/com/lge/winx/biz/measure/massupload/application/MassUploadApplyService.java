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
import com.lge.winx.biz.measure.massupload.application.apply.MassUploadGroupApplyTransactionExecutor;
import com.lge.winx.biz.measure.massupload.application.apply.MassUploadMeasureGroupApplyCoordinator;
import com.lge.winx.biz.measure.massupload.application.code.MassUploadInputCodeResolver;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadApplyResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TargetInitiativeWithStaffing;
import com.lge.winx.biz.measure.massupload.application.parse.MassUploadExcelParser;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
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
 * Mass Upload <b>적용(Apply)</b> 단계 오케스트레이션.
 * <p>검증({@link MassUploadValidationResult})에서 통과한 Measure 행에 한해 DB를 갱신한다. 파싱·검증은 이 서비스 범위 밖이다.</p>
 *
 * <p><b>한 요청 안에서의 순서</b></p>
 * <ol>
 *   <li>{@link #buildApplyContext} — 엑셀 텍스트→코드 맵, 모듈/워크스트림/프로젝트/이니셔티브 조회 캐시</li>
 *   <li>{@link #prepareTreeAndMeasures} — 시트의 Module~Initiative 경로에 맞춰 노드 트리 보강(없으면 생성), 기존 Measure의 initiative 불일치 시 이동</li>
 *   <li>{@link #applyMeasuresTasksAndPotentials} — 그룹마다 {@link MassUploadMeasureGroupApplyCoordinator} 로 Measure 등록/수정·레벨별 Task/Potential</li>
 * </ol>
 *
 * <p><b>그룹당 흐름</b>: {@link MassUploadMeasureGroupApplyCoordinator} 가 (1) 수정 vs 등록을 나누고,
 * (2) DB {@code measure_level_code} 에 맞는 레벨별 프로세서(IL0/IL1/IL2)로 위임한다. 각 프로세서 안에서 Measure·Task·Potential 범위가 정해진다.</p>
 *
 * <p><b>위임</b>: 실제 INSERT/UPDATE는 {@code application.apply} 패키지와 {@link NodeMeasureCommandPort}에 위임한다.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MassUploadApplyService {

    /** Measure 조회(레벨·initiative·tracking) */
    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    /** Measure 임시저장·initiative 이동 시 UPDATE */
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    /** 사업 소속 모듈/WS/프로젝트/이니셔티브 조회 */
    private final NodeTreeQueryPort nodeTreeQueryPort;
    /** 트리에 WS·Project·Initiative 없을 때 생성 */
    private final NodeCreateUseCase nodeCreateUseCase;
    /** Measure Type·Account·Frequency·Customized 등 lookup 엔티티 */
    private final LookUpCodeQueryPort lookUpCodeQueryPort;
    /** Legal Entity·Task Status 등 공통 코드 맵 */
    private final ComCodeQueryUseCase comCodeQueryUseCase;
    /** Department 이름 → 코드 */
    private final MassUploadInputCodeResolver massUploadInputCodeResolver;
    /** Measure 그룹 단위: 등록/수정 → 레벨별 Measure·Task·Potential */
    private final MassUploadMeasureGroupApplyCoordinator massUploadMeasureGroupApplyCoordinator;
    /** 그룹 1건을 독립 REQUIRES_NEW 트랜잭션으로 실행 — 한 그룹 실패가 다른 그룹을 롤백하지 않도록 격리 */
    private final MassUploadGroupApplyTransactionExecutor massUploadGroupApplyTransactionExecutor;
    /** 노드 이동 이력 직접 저장 (measure_log 미적재, TmpIL01 동일 패턴) */
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    /** 노드 이동 시 old/new initiative → moduleId 조회 */
    private final InitiativeContextQueryUseCase initiativeContextQueryUseCase;

    /**
     * 검증 통과한 Measure 그룹만 DB에 반영한다.
     *
     * @param nodeBusinessId 사업(node_business) ID
     * @param map            키 = Measure ID(tracking) 또는 Mapping Code → 해당 Measure 행 + Task/Potential 묶음
     * @param validationResult 검증 단계 산출물({@code appliedItems}에 올라간 키만 처리)
     * @return 신규 생성 시 mappingCode→trackingId, 응답 groupView용 groupKey→nodeMeasureId
     */
    public MassUploadApplyResult apply(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                       MassUploadValidationResult validationResult) {
        // 응답 조립용: 신규 행(mapping code) → 생성 직후 부여된 trackingId, groupView용 map 키 → node_measure.id
        Map<String, String> mappingCodeToTrackingId = new LinkedHashMap<>();
        Map<String, Long> groupKeyToNodeMeasureId = new LinkedHashMap<>();
        // 파싱/검증 결과 없으면 적용할 대상 자체가 없음
        if (map == null || validationResult == null) {
            return MassUploadApplyResult.builder()
                    .mappingCodeToTrackingId(mappingCodeToTrackingId)
                    .groupKeyToNodeMeasureId(groupKeyToNodeMeasureId)
                    .build();
        }
        // 검증에서 "적용됨"으로 표시된 Measure Upload 행의 그룹 키만 (trackingId 우선, 없으면 mapping code)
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
        // lookup 맵 + 모듈~이니셔티브 인덱스 (시트 문자열 → 노드·코드)
        log.debug("[MassUpload] building apply context | nodeBusinessId={}", nodeBusinessId);
        ApplyContext ctx = buildApplyContext(nodeBusinessId, map, validationResult);
        // 시트 경로에 맞춰 워크스트림/프로젝트/이니셔티브 없으면 생성, 기존 Measure initiative 불일치 시 이동
        log.debug("[MassUpload] preparing tree and measures | nodeBusinessId={}", nodeBusinessId);
        prepareTreeAndMeasures(nodeBusinessId, map, validationResult, ctx, updId);
        // map 전체를 돌되 appliedKeys·measureRow 있는 그룹만 — 그룹당 처리는 코디네이터·레벨 프로세서에 위임
        log.debug("[MassUpload] applying measures/tasks/potentials loop | nodeBusinessId={}", nodeBusinessId);
        applyMeasuresTasksAndPotentials(nodeBusinessId, map, appliedKeys, validationResult, ctx, updId, mappingCodeToTrackingId, groupKeyToNodeMeasureId);
        // newMeasureCount 로그: 이번 요청에서 신규 생성되어 mappingCode 맵에 등재된 건수
        log.info("[MassUpload] apply finished | nodeBusinessId={} newMeasureCount={}", nodeBusinessId, mappingCodeToTrackingId.size());

        return MassUploadApplyResult.builder()
                .mappingCodeToTrackingId(mappingCodeToTrackingId)
                .groupKeyToNodeMeasureId(groupKeyToNodeMeasureId)
                .build();
    }

    /** 감사/수정자 컬럼용. 컨텍스트에 회원 번호 없으면 시스템 ID. */
    private static String resolveUpdId() {
        String updId = ContextInfoUtil.getContextMemberNoToString();
        return (updId != null && !updId.isBlank()) ? updId : SYSTEM_ID;
    }

    /**
     * 적용 대상 키마다 {@link MassUploadMeasureGroupApplyCoordinator}로 Measure 그룹(등록/수정·레벨별 Measure/Task/Potential)을 처리한다.
     * <ul>
     *   <li>기존 Measure: 코디네이터가 선조회한 {@code measure_level_code}로 IL0/IL1/IL2 프로세서 선택 → 프로세서가 Measure UPDATE 후 Task/Potential</li>
     *   <li>신규 Measure: 코디네이터가 CREATE 후 재조회한 레벨로 프로세서 선택 → 프로세서는 Task/Potential(IL0는 생략)</li>
     *   <li><b>Measure Upload 행이 없는 그룹</b>({@code measureRow == null})은 여기서 제외된다. Task·Potential만 있는 키는
     *       검증/맵 구성 단계에서 처리되지 않으면 Apply 루프에도 안 들어온다.</li>
     * </ul>
     */
    private void applyMeasuresTasksAndPotentials(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                                 Set<String> appliedKeys, MassUploadValidationResult validationResult,
                                                 ApplyContext ctx, String updId, Map<String, String> mappingCodeToTrackingId,
                                                 Map<String, Long> groupKeyToNodeMeasureId) {
        boolean firstRowLogged = false;
        // 파서가 만든 map 전체를 순회하되, 검증에서 applied된 Measure 그룹 키만 처리
        for (Map.Entry<String, MeasureTaskPotentialDto> entry : map.entrySet()) {
            String key = entry.getKey();
            if (!appliedKeys.contains(key)) {
                continue;
            }
            MeasureTaskPotentialDto dto = entry.getValue();
            // Measure Upload 시트 행이 없으면 이 키는 스킵(Task·Potential만 있는 orphan 키 등)
            if (dto.getMeasureRow() == null) {
                continue;
            }

            // 운영 로그: 첫 적용 행만 원문 셀 덤프 (노이즈 방지)
            if (!firstRowLogged) {
                logFirstAppliedRow(key, dto.getMeasureRow());
                firstRowLogged = true;
            }
            // measure 그룹: 수정 vs 등록 → 레벨별 프로세서(Measure·Task·Potential) 형식으로 진행
            applyOneAppliedMeasureGroup(nodeBusinessId, key, dto, validationResult, ctx, updId, mappingCodeToTrackingId, groupKeyToNodeMeasureId);
        }
    }

    /**
     * 검증 단계에서 이미 통과한 <b>Measure 그룹 1건</b>을 코디네이터에 넘긴다.
     * <p>{@link #resolveTrackingIdForKey}: applied item에 실제 Measure ID(tracking)가 있으면 기존 행 수정 분기,
     * 신규 행은 tracking이 비어 있고 map 키가 mapping code이므로 등록 분기로 간다.</p>
     */
    private void applyOneAppliedMeasureGroup(Long nodeBusinessId, String key, MeasureTaskPotentialDto dto,
                                             MassUploadValidationResult validationResult, ApplyContext ctx, String updId,
                                             Map<String, String> mappingCodeToTrackingId,
                                             Map<String, Long> groupKeyToNodeMeasureId) {
        String trackingIdFromValidation = resolveTrackingIdForKey(key, validationResult);
        try {
            if (trackingIdFromValidation != null && !trackingIdFromValidation.isBlank()) {
                // 기등록: 독립 트랜잭션(REQUIRES_NEW)으로 실행 — 실패해도 이 그룹만 롤백
                massUploadGroupApplyTransactionExecutor.applyExistingGroup(
                        nodeBusinessId, key, trackingIdFromValidation, dto, updId, ctx, groupKeyToNodeMeasureId);
            } else {
                // 신규: 독립 트랜잭션(REQUIRES_NEW)으로 실행 — 실패해도 이 그룹만 롤백
                massUploadGroupApplyTransactionExecutor.applyNewGroup(
                        nodeBusinessId, key, dto, updId, ctx, groupKeyToNodeMeasureId, mappingCodeToTrackingId);
            }
        } catch (Exception e) {
            log.warn("[MassUpload] group apply failed, rolled back | key={} trackingId={} reason={}",
                    key, trackingIdFromValidation, e.getMessage());
        }
    }

    /** 운영 디버깅용: 첫 번째 적용 Measure 행의 원본 셀·파싱 요약 로그. */
    private void logFirstAppliedRow(String key, MeasureUploadRowDto row) {
        String startYearCell = MassUploadApplyCellSupport.cell(row, MassUploadHeader.START_YEAR);
        String endYearCell = MassUploadApplyCellSupport.cell(row, MassUploadHeader.END_YEAR);
        // 원본 맵 전체 (헤더→값)
        log.info("[MassUpload] first applied row data | key={} | cells={}", key, row.getCells());
        // Y 접두 등 파싱 전후·주요 컬럼만 한 줄 요약
        log.info("[MassUpload] first row parsed | startYearRaw={} endYearRaw={} startYear={} endYear={} | measureType={} legalEntity={} costCenter={} descriptionPresent={} ohAccount={}",
                startYearCell, endYearCell, MassUploadApplyCellSupport.parseYear(startYearCell), MassUploadApplyCellSupport.parseYear(endYearCell),
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_TYPE), MassUploadApplyCellSupport.cell(row, MassUploadHeader.LEGAL_ENTITY), MassUploadApplyCellSupport.cellDepartment(row),
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.DESCRIPTION) != null, MassUploadApplyCellSupport.cell(row, MassUploadHeader.OH_ACCOUNT));
    }

    /**
     * {@code appliedItems} 중 Measure Upload 시트만 모아, 그룹 키 집합을 만든다.
     * 키 = {@code trackingId}가 있으면 그 값, 없으면 {@code mappingCode}(신규 행).
     */
    private Set<String> collectAppliedKeys(MassUploadValidationResult validationResult) {
        Set<String> keys = new java.util.LinkedHashSet<>();
        for (MassUploadAppliedItemDto item : validationResult.getAppliedItems()) {
            // Task/Potential 시트의 applied 행은 여기서 제외 — map 키는 Measure 그룹 기준만
            if (!MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(item.getSheet())) {
                continue;
            }
            // map의 entry key와 동일한 식별자로 맞춤 (기존=trackingId, 신규=mapping code)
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
     * 적용에 필요한 코드 맵·트리 인덱스를 한 번에 적재한다.
     * <p>모듈이 없으면 조기 반환(워크스트림 이하 맵은 비어 있음).</p>
     * <p>{@code map}, {@code validationResult}는 시그니처 호환용으로 현재 단계에서 사용하지 않는다.</p>
     */
    private ApplyContext buildApplyContext(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                           MassUploadValidationResult validationResult) {
        ApplyContext ctx = new ApplyContext();
        // --- 엑셀 표시값 → DB 코드 (Measure/Task/Potential 적용 시 resolve) ---
        ctx.setMeasureTypeNameEnToCode(buildMeasureTypeNameEnToCodeMap(nodeBusinessId));
        ctx.setLegalEntityNameEnToCode(comCodeQueryUseCase.getLegalEntityNameEnToCodeMap());
        ctx.setDepartmentNameEnToCode(massUploadInputCodeResolver.getDepartmentNameToCodeMap());
        ctx.setTaskStatusNameEnToCode(comCodeQueryUseCase.getTaskStatusNameEnToCodeMap());
        ctx.setAccountByNameEn(buildAccountByNameEnMap(nodeBusinessId));
        ctx.setFrequencyNameEnToCode(buildFrequencyNameEnToCodeMap(nodeBusinessId));
        ctx.setCustomizedNameToCode(buildCustomizedNameToCodeMap(nodeBusinessId));
        ctx.setOhAccountValidCodes(buildOhAccountValidCodes(nodeBusinessId));
        ctx.setOhAccountNameEnToCode(buildOhAccountNameEnToCodeMap(nodeBusinessId));

        // --- 사업 소속 노드 트리: 이름(소문자)·복합키로 역조회 (Module/WS/Project/Ini 시트 컬럼) ---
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
                // moduleId + 소문자 이름 → 워크스트림 (시트 "Module"·"Workstream" 문자열로 역참조)
                ctx.getWorkstreamByKey().put(w.getNodeModuleId() + ":" + w.getName().trim().toLowerCase(), w);
            }
        }
        List<Long> workstreamIds = workstreams.stream().map(NodeWorkstream::getId).toList();
        List<NodeProject> projects = nodeTreeQueryPort.findProjectsByWorkstreamIds(workstreamIds);
        for (NodeProject p : projects) {
            if (p.getName() != null && !p.getName().isBlank()) {
                // workstreamId + 프로젝트명
                ctx.getProjectByKey().put(p.getNodeWorkstreamId() + ":" + p.getName().trim().toLowerCase(), p);
            }
        }
        List<NodeInitiative> initiatives = nodeTreeQueryPort.findInitiativesByBusinessId(nodeBusinessId);
        for (NodeInitiative i : initiatives) {
            if (i.getName() == null || i.getName().isBlank()) {
                continue;
            }
            String nameLower = i.getName().trim().toLowerCase();
            // 프로젝트 하위 이니셔티브 vs 워크스트림 직속 이니셔티브 둘 다 인덱싱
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
     * 적용 전에 트리를 시트 내용과 맞춘다.
     * <ul>
     *   <li>Module~Initiative 경로가 있으면 {@link #resolveOrCreateInitiativePath}로 노드 생성·캐시 갱신 후 {@link ApplyContext#putTargetContext}</li>
     *   <li>기존 Measure의 initiative가 시트 경로와 다르면 {@link #moveMeasureToInitiative}로 IL0 임시저장 갱신</li>
     * </ul>
     */
    private void prepareTreeAndMeasures(Long nodeBusinessId, Map<String, MeasureTaskPotentialDto> map,
                                        MassUploadValidationResult validationResult, ApplyContext ctx, String updId) {
        Set<String> appliedKeys = collectAppliedKeys(validationResult);
        // applied Measure마다 시트상 트리 경로가 있으면 노드 보강·신규 Measure 생성 시 initiative 컨텍스트로 사용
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
            // Workstream·Initiative 필수. Project는 선택 — 없으면 WS 직속 Initiative 분기
            TargetInitiativeWithStaffing target = resolveOrCreateInitiativePath(nodeBusinessId, ctx, module,
                    MassUploadApplyCellSupport.cell(row, MassUploadHeader.WORKSTREAM),
                    MassUploadApplyCellSupport.cell(row, MassUploadHeader.PROJECT),
                    MassUploadApplyCellSupport.cell(row, MassUploadHeader.INITIATIVE));
            if (target != null) {
                ctx.putTargetContext(key, target);
            }
            String trackingId = resolveTrackingIdForKey(key, validationResult);
            // 신규 행은 아직 trackingId 없음 → initiative 이동 대상 아님
            if (trackingId != null && !trackingId.isBlank()) {
                Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
                if (measureOpt.isPresent() && target != null
                        && !java.util.Objects.equals(measureOpt.get().getNodeInitiativeId(), target.getInitiativeContext().getInitiativeId())) {
                    moveMeasureToInitiative(measureOpt.get(), target, updId);
                }
            }
        }
    }

    /**
     * Module 기준으로 Workstream → (선택) Project → Initiative 를 찾거나 생성한다.
     * <p>Project 이름이 비어 있으면 Workstream 바로 아래 Initiative 분기를 탄다.</p>
     *
     * @return 신규 생성 포함, 최종 Initiative 와 staffing ID 묶음. Workstream/Initiative 이름 필수.
     */
    private TargetInitiativeWithStaffing resolveOrCreateInitiativePath(Long nodeBusinessId, ApplyContext ctx, NodeModule module,
                                                                     String workstreamName, String projectName, String initiativeName) {
        if ((workstreamName == null || workstreamName.isBlank()) || (initiativeName == null || initiativeName.isBlank())) {
            return null;
        }
        // 1) Workstream: 캐시에 없으면 Module 하위로 생성 후 ctx 반영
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
        // 2) Project: 시트에 이름이 있을 때만 — 없으면 projectId=null 로 WS 직속 Initiative 경로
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
        // 3) Initiative: 프로젝트가 있으면 Project → Initiative, 없으면 Workstream → Initiative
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
        // 4) Measure 생성/applyMeasureCreate 에 넘길 initiative·상위 노드 ID 묶음 + staffing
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

    /**
     * 시트상 Initiative와 DB의 {@code node_measure.node_initiative_id}가 다를 때, Measure를 새 Initiative로 붙인다.
     * <p>IL0 임시저장 컬럼만 갱신한다(이름·연도 등은 기존 DB 값 유지, staffing은 타겟 우선).</p>
     */
    private void moveMeasureToInitiative(NodeMeasure measure, TargetInitiativeWithStaffing target, String updId) {
        InitiativeContextDto t = target.getInitiativeContext();
        // initiative 변경 + staffing은 타겟 우선, 나머지 Measure 필드는 기존 DB 값 유지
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
        command.setCurrencyCode(MassUploadCurrencyResolver.coalesceMeasureCurrency(measure.getCurrencyCode()));
        // IL1 전용 컬럼은 건드리지 않음 — 트리 이동만 IL0 임시저장 경로로 반영
        nodeMeasureCommandPort.updateTemporaryForIL0(measure.getId(), command, updId);

        // 노드 이동 이력: initiative 변경 시 node_measure_history에 MOVE_NODE 적재 (measure_log 미적재 — TmpIL01 동일 패턴)
        Long fromModuleId = initiativeContextQueryUseCase.getContext(measure.getNodeInitiativeId()).getModuleId();
        Long toModuleId = t.getModuleId();
        NodeMeasure updatedMeasure = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(
                        measure.getTrackingId(), measure.getNodeBusinessId())
                .orElse(measure);
        NodeMeasureHistoryChangeCommand historyCommand = NodeMeasureHistoryChangeCommandMapper.from(
                updatedMeasure, fromModuleId, toModuleId);
        historyCommand.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.MOVE_NODE.getCode());
        historyCommand.setIsChangedNodeModuleId(!java.util.Objects.equals(fromModuleId, toModuleId));
        historyCommand.setIsChangedNodeInitiativeId(true);
        nodeMeasureHistoryCommandPort.saveChangeRecord(historyCommand, updId);
        log.debug("[MassUpload] measure moved to initiative measureId={} initiativeId={}", measure.getId(), t.getInitiativeId());
    }

    /** staffing 등: 시트/타겟에 값이 있으면 그걸 쓰고 없으면 Measure 기존값 */
    private static Long coalesce(Long preferred, Long fallback) {
        return preferred != null ? preferred : fallback;
    }

    /**
     * {@code key}(= applied에서 쓰는 그룹 키)에 대응하는 Measure Upload applied 행의 <b>실제 Measure ID</b>만 반환.
     * <p>신규 행은 applied item에 trackingId가 비어 있을 수 있어 {@code null} → 생성 분기로 이어진다.</p>
     */
    private String resolveTrackingIdForKey(String key, MassUploadValidationResult validationResult) {
        for (MassUploadAppliedItemDto item : validationResult.getAppliedItems()) {
            if (!MassUploadExcelParser.SHEET_MEASURE_UPLOAD.equals(item.getSheet())) {
                continue;
            }
            // applied 행의 "그룹 키"는 trackingId 또는 mappingCode — map entry key와 동일해야 함
            String k = item.getTrackingId() != null && !item.getTrackingId().isBlank()
                    ? item.getTrackingId()
                    : item.getMappingCode();
            if (key.equals(k)) {
                // 신규는 item.trackingId 가 null → 호출부에서 생성 분기
                return item.getTrackingId();
            }
        }
        return null;
    }

    /** Measure Type 엑셀 표시명(영문, 소문자 키) → 코드 */
    private Map<String, String> buildMeasureTypeNameEnToCodeMap(Long nodeBusinessId) {
        List<MeasureType> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureType(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureType();
        Map<String, String> map = new LinkedHashMap<>();
        for (MeasureType e : list) {
            if (e.getNameEn() != null && !e.getNameEn().isBlank()) {
                // 키는 엑셀 입력과 매칭되도록 소문자·trim
                map.put(e.getNameEn().trim().toLowerCase(), e.getCode());
            }
        }
        return map;
    }

    /** Potential Account2 해석용 account nameEn → 엔티티 */
    private Map<String, MeasureAccount> buildAccountByNameEnMap(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        // 동일 nameEn 중복 시 첫 항목 유지(검증 단계와 동일하게 맞춤)
        return list.stream()
                .filter(e -> e.getNameEn() != null && !e.getNameEn().isBlank())
                .collect(Collectors.toMap(e -> e.getNameEn().trim().toLowerCase(), e -> e, (a, b) -> a, LinkedHashMap::new));
    }

    /** Frequency 표시명 → 코드 (IL1 필드 적용) */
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

    /** Customized 표시명 → 코드 (IL1 필드 적용; 키는 name 소문자) */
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

    /**
     * OH Account 검증·적용에 쓰는 허용 코드 집합(level 2, AC0052 계열 제외).
     * {@link com.lge.winx.biz.lookup.enums.MeasureAccountExcludedFromManagement}
     */
    private Set<String> buildOhAccountValidCodes(Long nodeBusinessId) {
        List<MeasureAccount> list = nodeBusinessId != null
                ? lookUpCodeQueryPort.getActiveMeasureAccount(nodeBusinessId)
                : lookUpCodeQueryPort.getActiveMeasureAccount();
        String excludeCode = MeasureAccountExcludedFromManagement.OTHERS_KPIS_CHILD.getCode();
        // level 2만 + 관리 제외 계열 코드 제거 — 검증(MassUploadValidationService)과 동일 스코프
        return list.stream()
                .filter(a -> a.getLevel() != null && a.getLevel() == 2)
                .filter(a -> !excludeCode.equals(a.getCode()))
                .map(MeasureAccount::getCode)
                .collect(Collectors.toSet());
    }

    /** OH Account 영문명 → 코드 (검증 단계와 동일 제외 규칙) */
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

