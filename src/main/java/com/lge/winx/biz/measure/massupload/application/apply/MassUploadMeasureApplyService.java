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
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

/**
 * Mass Upload — Measure <b>신규 생성</b>만 수행한다. 시트 → DB 동기화는 {@link MassUploadMeasureSheetRowSyncService}를
 * 코디네이터에서 호출한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MassUploadMeasureApplyService {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;
    private final InitiativeOwnerContextQueryUseCase initiativeOwnerContextQueryUseCase;
    private final MassUploadMeasureOwnerResolver massUploadMeasureOwnerResolver;

    /**
     * 신규 Measure 엔티티 생성. 시트 반영은 {@link MassUploadMeasureGroupApplyCoordinator}가
     * {@link MassUploadMeasureSheetRowSyncService}로 이어서 처리한다.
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
            // 시트에 initiative 매핑 없으면 비즈니스 단위 임시 컨텍스트
            initiativeContext = tempInitiativeContextQueryUseCase.getTempContext(nodeBusinessId);
        }

        String measureOwnerRaw = MassUploadApplyCellSupport.cell(row, MassUploadHeader.MEASURE_OWNER);
        Long measureOwnerId = massUploadMeasureOwnerResolver.resolveMeasureOwnerId(measureOwnerRaw);
        if (measureOwnerId == null) {
            // 셀에 Owner 없으면 Module Leader 순으로 폴백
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
        // NodeMeasure 생성 API 요청 조립 (staffing 있으면 PMO/리더 등 포함)
        CreateNodeMeasureRequest request = buildCreateNodeMeasureRequest(
                nodeBusinessId, name, measureOwnerId, initiativeContext, row, target, dto);

        log.info("[MassUpload] creating measure | key={} name={} initiativeId={} measureOwnerId={} businessId={}",
                key, request.getName(), request.getInitiativeId(), request.getMeasureOwnerId(), request.getBusinessId());
        // 기본 Measure 엔티티 생성
        Long nodeMeasureId;
        try {
            nodeMeasureId = nodeMeasureCommandUseCase.create(request);
        } catch (CustomApiException e) {
            log.warn("[MassUpload] create skipped (validation failed in service) | key={} name={} errorCode={}",
                    key, request.getName(), e.getMessage());
            return null;
        }
        Optional<NodeMeasure> created = nodeMeasureQueryPort.findById(nodeMeasureId);
        if (created.isEmpty()) {
            return null;
        }
        NodeMeasure measure = created.get();
        String newTrackingId = measure.getTrackingId();
        if (key != null && groupKeyToNodeMeasureId != null) {
            groupKeyToNodeMeasureId.put(key, measure.getId());
        }

        log.debug("[MassUpload] measure created key={} trackingId={}", key, newTrackingId);
        return newTrackingId;
    }

    /**
     * Mass Upload 신규 Measure 생성 요청. initiative 컨텍스트·행 값·target staffing을 한 객체로 묶는다.
     */
    private static CreateNodeMeasureRequest buildCreateNodeMeasureRequest(
            Long nodeBusinessId,
            String name,
            Long measureOwnerId,
            InitiativeContextDto initiativeContext,
            MeasureUploadRowDto row,
            TargetInitiativeWithStaffing target,
            MeasureTaskPotentialDto dto) {
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setName(name.trim());
        request.setBusinessId(nodeBusinessId);
        request.setMeasureOwnerId(measureOwnerId);
        request.setModuleId(initiativeContext.getModuleId());
        request.setWorkstreamId(initiativeContext.getWorkstreamId());
        request.setProjectId(initiativeContext.getProjectId());
        request.setInitiativeId(initiativeContext.getInitiativeId());
        request.setDescription(MassUploadApplyCellSupport.cell(row, MassUploadHeader.DESCRIPTION));
        String sheetCurrency = MassUploadCurrencyResolver.toCurrencyCode(MassUploadApplyCellSupport.cell(row, MassUploadHeader.CURRENCY));
        String fromPotential = MassUploadCurrencyResolver.unifiedCurrencyFromPotentialRows(dto != null ? dto.getPotentialRows() : null)
                .orElse(null);
        request.setCurrency(MassUploadCurrencyResolver.coalesceMeasureCurrency(fromPotential, sheetCurrency));
        if (target != null && target.hasStaffing()) {
            request.setPmoId(target.getPmoId());
            request.setModuleLeaderId(target.getModuleLeaderId());
            request.setModuleControllerId(target.getModuleControllerId());
            request.setBoardCoachId(target.getBoardCoachId());
        }
        return request;
    }
}
