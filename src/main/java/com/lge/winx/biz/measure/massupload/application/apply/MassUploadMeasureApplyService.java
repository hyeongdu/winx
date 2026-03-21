package com.lge.winx.biz.measure.massupload.application.apply;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.InitiativeOwnerContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeOwnerContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.measure.massupload.application.constants.MassUploadHeader;
import com.lge.winx.biz.measure.massupload.application.dto.ApplyContext;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureUploadRowDto;
import com.lge.winx.biz.measure.massupload.application.dto.TargetInitiativeWithStaffing;
import com.lge.winx.biz.measure.massupload.application.support.MassUploadCurrencyResolver;
import com.lge.winx.biz.measure.massupload.persistence.port.MassUploadMeasureQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.common.enums.LegalEntityCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Mass Upload — Measure 신규 생성·기존 수정 적용 (IL0 필드 / IL1 필드 / 시트 레벨 / status 보정).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadMeasureApplyService {

    private final MassUploadMeasureQueryPort massUploadMeasureQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;
    private final InitiativeOwnerContextQueryUseCase initiativeOwnerContextQueryUseCase;
    private final UserQueryPort userQueryPort;
    private final MassUploadMeasureIl0FieldsApplier massUploadMeasureIl0FieldsApplier;
    private final MassUploadMeasureIl1FieldsApplier massUploadMeasureIl1FieldsApplier;
    private final MassUploadMeasureSheetLevelApplier massUploadMeasureSheetLevelApplier;
    private final MassUploadApplyMeasureStatusApplier massUploadApplyMeasureStatusApplier;

    /**
     * 기존 Measure 수정. 엑셀 행 기준으로 IL0 필드 반영. measure_level_code는 변경하지 않는다.
     */
    public void applyMeasureUpdate(Long nodeBusinessId, String mapKey, String trackingId, MeasureTaskPotentialDto dto, String updId,
                                   ApplyContext ctx, Map<String, Long> groupKeyToNodeMeasureId) {
        Optional<NodeMeasure> measureOpt = massUploadMeasureQueryPort.findByTrackingIdAndNodeBusinessId(trackingId, nodeBusinessId);
        if (measureOpt.isEmpty()) {
            return;
        }
        NodeMeasure measure = measureOpt.get();
        if (mapKey != null && groupKeyToNodeMeasureId != null) {
            groupKeyToNodeMeasureId.put(mapKey, measure.getId());
        }
        MeasureUploadRowDto row = dto.getMeasureRow();
        Integer startYear = MassUploadApplyCellSupport.parseYear(MassUploadApplyCellSupport.cell(row, MassUploadHeader.START_YEAR));
        Integer endYear = MassUploadApplyCellSupport.parseYear(MassUploadApplyCellSupport.cell(row, MassUploadHeader.END_YEAR));
        String name = MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_NAME);
        String measureTypeCode = MassUploadApplyCellSupport.resolveCodeFromMap(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_TYPE), ctx.getMeasureTypeNameEnToCode());
        String legalEntityCode = MassUploadApplyCellSupport.resolveCodeFromMap(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.LEGAL_ENTITY), ctx.getLegalEntityNameEnToCode());
        String departmentCode = MassUploadApplyCellSupport.resolveDepartmentCode(
                MassUploadApplyCellSupport.cell(row, MassUploadHeader.DEPARTMENT), ctx);
        Long measureOwnerId = resolveMeasureOwnerId(MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_OWNER));
        String currencyCode = MassUploadCurrencyResolver.toCurrencyCode(MassUploadApplyCellSupport.cell(row, MassUploadHeader.CURRENCY));

        String levelCode = measure.getMeasureLevelCode();
        boolean useDefaults = MeasureLevelCode.IL1.getCode().equals(levelCode) || MeasureLevelCode.IL2.getCode().equals(levelCode);
        if (useDefaults) {
            if (legalEntityCode == null || legalEntityCode.isBlank()) {
                legalEntityCode = LegalEntityCode.NOT_APPLIED.getCode();
            }
            if (departmentCode == null || departmentCode.isBlank()) {
                departmentCode = measure.getDepartmentCode();
            }
        }

        NodeMeasureTemporarySaveCommand command = new NodeMeasureTemporarySaveCommand();
        command.setInitiativeId(measure.getNodeInitiativeId());
        command.setName(name != null && !name.isBlank() ? name : measure.getName());
        command.setLegalEntityCode(legalEntityCode != null ? legalEntityCode : measure.getMeasureLegalEntityCode());
        command.setCostCenterCode(measure.getMeasureCostCenterCode());
        command.setDepartmentCode(departmentCode != null ? departmentCode : measure.getDepartmentCode());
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

        massUploadApplyMeasureStatusApplier.enforceMeasureStatusByLevel(measure);
        log.debug("[MassUpload] measure updated trackingId={}", trackingId);
    }

    /**
     * 신규 Measure 생성 후 IL0/IL1 필드·시트 레벨·status 반영.
     *
     * @return 새 trackingId 또는 실패 시 null
     */
    public String applyMeasureCreate(Long nodeBusinessId, String key, MeasureTaskPotentialDto dto, String updId,
                                     ApplyContext ctx, Map<String, Long> groupKeyToNodeMeasureId) {
        MeasureUploadRowDto row = dto.getMeasureRow();
        String name = MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_NAME);
        if (name == null || name.isBlank()) {
            log.warn("[MassUpload] create skipped | key={} Measure Name empty", key);
            return null;
        }

        TargetInitiativeWithStaffing target = ctx.getTargetContext(key);
        InitiativeContextDto initiativeContext;
        if (target != null) {
            initiativeContext = target.getInitiativeContext();
        } else {
            initiativeContext = tempInitiativeContextQueryUseCase.getTempContext(nodeBusinessId);
        }

        String measureOwnerRaw = MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_OWNER);
        Long measureOwnerId = resolveMeasureOwnerId(measureOwnerRaw);
        if (measureOwnerId == null) {
            if (target != null && target.getModuleLeaderId() != null) {
                measureOwnerId = target.getModuleLeaderId();
            } else if (initiativeContext.getInitiativeId() != null) {
                InitiativeOwnerContextDto oc = initiativeOwnerContextQueryUseCase.getOwnerContext(initiativeContext.getInitiativeId());
                if (oc != null && oc.getModuleLeaderId() != null) {
                    measureOwnerId = oc.getModuleLeaderId();
                }
            }
        }
        if (measureOwnerId == null) {
            log.warn("[MassUpload] create skipped | key={} Measure Owner empty and no Module Leader fallback on initiative", key);
            return null;
        }
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setName(name.trim());
        request.setBusinessId(nodeBusinessId);
        request.setMeasureOwnerId(measureOwnerId);
        request.setModuleId(initiativeContext.getModuleId());
        request.setWorkstreamId(initiativeContext.getWorkstreamId());
        request.setProjectId(initiativeContext.getProjectId());
        request.setInitiativeId(initiativeContext.getInitiativeId());
        request.setDescription(MassUploadApplyCellSupport.cell(row, MassUploadHeader.DESCRIPTION));
        request.setCurrency(MassUploadCurrencyResolver.toCurrencyCode(MassUploadApplyCellSupport.cell(row, MassUploadHeader.CURRENCY)));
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
        if (key != null && groupKeyToNodeMeasureId != null) {
            groupKeyToNodeMeasureId.put(key, measure.getId());
        }

        massUploadMeasureIl0FieldsApplier.applyTemporaryIl0FromNewMeasureRow(measure, row, ctx, updId);
        massUploadMeasureIl1FieldsApplier.applyTemporaryIl1FromNewMeasureRow(measure.getId(), row, ctx, updId);
        massUploadMeasureSheetLevelApplier.syncSheetLevelToDb(measure.getId(), row);

        NodeMeasure measureForStatus = nodeMeasureQueryPort.findById(measure.getId()).orElse(measure);
        massUploadApplyMeasureStatusApplier.enforceMeasureStatusByLevel(measureForStatus);

        log.debug("[MassUpload] measure created key={} trackingId={}", key, newTrackingId);
        return newTrackingId;
    }

    private Long resolveMeasureOwnerId(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        Long byId = MassUploadApplyCellSupport.parseLong(trimmed);
        if (byId != null) {
            return byId;
        }
        return userQueryPort.findByEmail(trimmed)
                .map(User::getId)
                .orElse(null);
    }
}
