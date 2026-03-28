package com.lge.winx.biz.measure.nodemeasure.application.mapper;

import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTemporarySaveHistoryLogCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import java.util.Objects;

/**
 * NodeMeasure → NodeMeasureHistoryChangeCommand 변환. 변경 이력 저장 서비스에서 공통 사용.
 * node_measure_history 테이블(엔티티)에 있는 컬럼만 매핑한다.
 * (initiative context 조회가 필요하면
 * {@link com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureHistoryChangeCommandFactory}
 * 사용.)
 */
public final class NodeMeasureHistoryChangeCommandMapper {

    private NodeMeasureHistoryChangeCommandMapper() {
    }

    /**
     * NodeMeasure 기준으로 Command 생성. fromNodeModuleId, toNodeModuleId는 null.
     */
    public static NodeMeasureHistoryChangeCommand from(NodeMeasure m) {
        return from(m, null, null);
    }

    /**
     * NodeMeasure 기준으로 Command 생성 후, 외부에서 받은 fromNodeModuleId, toNodeModuleId를 설정.
     * 노드 이동 등 node_module 변경 이력 저장 시 사용.
     */
    public static NodeMeasureHistoryChangeCommand from(NodeMeasure m, Long fromNodeModuleId, Long toNodeModuleId) {
        NodeMeasureHistoryChangeCommand c = new NodeMeasureHistoryChangeCommand();
        c.setNodeMeasureId(m.getId());
        c.setNodeBusinessId(m.getNodeBusinessId());
        c.setTrackingId(m.getTrackingId());
        c.setDescription(m.getDescription());
        c.setMeasureLevelCode(m.getMeasureLevelCode());
        c.setMeasureTypeCode(m.getMeasureTypeCode());
        c.setMeasureOwnerId(m.getMeasureOwnerId());
        c.setPmoId(m.getPmoId());
        c.setModuleControllerId(m.getModuleControllerId());
        c.setModuleLeaderId(m.getModuleLeaderId());
        c.setBoardCoachId(m.getBoardCoachId());
        c.setMeasureStatusCode(m.getMeasureStatusCode());
        c.setMeasureFrequencyCode(m.getMeasureFrequencyCode());
        c.setMeasureCustomizedCode(m.getMeasureCustomizedCode());
        c.setFromNodeModuleId(fromNodeModuleId);
        c.setToNodeModuleId(toNodeModuleId);
        c.setNodeInitiativeId(m.getNodeInitiativeId());
        c.setAssumptionOfMeasure(m.getAssumptionOfMeasure());
        c.setIsActive(m.getIsActive());
        // 변경된 필드만 true로 설정할 것이므로, 나머지는 false로 초기화
        c.setIsChangedDescription(false);
        c.setIsChangedMeasureLevelCode(false);
        c.setIsChangedMeasureOwnerId(false);
        c.setIsChangedPmoId(false);
        c.setIsChangedModuleControllerId(false);
        c.setIsChangedModuleLeaderId(false);
        c.setIsChangedBoardCoachId(false);
        c.setIsChangedIsActive(false);
        c.setIsChangedMeasureStatusCode(false);
        c.setIsChangedMeasureTypeCode(false);
        c.setIsChangedMeasureFrequencyCode(false);
        c.setIsChangedMeasureCustomizedCode(false);
        c.setIsChangedAssumptionOfMeasure(false);
        c.setIsChangedNodeModuleId(false);
        c.setIsChangedNodeInitiativeId(false);
        return c;
    }

    public static NodeMeasureHistoryChangeCommand fromIl2Save(NodeMeasure m, SaveNodeMeasureIl2Request request) {
        NodeMeasureHistoryChangeCommand c = from(m);
        c.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_INFO.getCode());

        c.setDescription(request.getDescription());
        c.setMeasureFrequencyCode(request.getMeasureFrequencyCode());
        c.setMeasureCustomizedCode(request.getMeasureCustomizedCode());
        c.setAssumptionOfMeasure(request.getAssumptionOfMeasure());

        // 변경 여부 설정
        c.setIsChangedDescription(!Objects.equals(m.getDescription(), request.getDescription()));
        c.setIsChangedMeasureFrequencyCode(
                !Objects.equals(m.getMeasureFrequencyCode(), request.getMeasureFrequencyCode()));
        c.setIsChangedMeasureCustomizedCode(
                !Objects.equals(m.getMeasureCustomizedCode(), request.getMeasureCustomizedCode()));
        c.setIsChangedAssumptionOfMeasure(
                !Objects.equals(m.getAssumptionOfMeasure(), request.getAssumptionOfMeasure()));

        c.setIsChangedMeasureStatusCode(false);
        c.setIsChangedMeasureTypeCode(false);
        return c;
    }

    /**
     * IL2 마사업 적용 완료 후 현재 {@link NodeMeasure} 스냅샷을 이력으로 남길 때 사용.
     * 필드 변경 여부 플래그는 모두 false(당시 전체 상태 기록).
     */
    public static NodeMeasureHistoryChangeCommand fromIl2MassUploadBaseline(NodeMeasure m) {
        NodeMeasureHistoryChangeCommand c = from(m);
        c.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_INFO.getCode());
        return c;
    }

    /**
     * Mass Upload IL2 기존 Measure — measure_owner 변경(UPDATE_STAFFING) 이력 커맨드.
     * measure_log는 적재하지 않으므로 saveChangeRecord 단독 사용.
     */
    public static NodeMeasureHistoryChangeCommand fromMassUploadUpdateStaffing(NodeMeasure after, NodeMeasure before) {
        NodeMeasureHistoryChangeCommand c = from(after);
        c.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_STAFFING.getCode());
        c.setIsChangedMeasureOwnerId(!Objects.equals(before.getMeasureOwnerId(), after.getMeasureOwnerId()));
        return c;
    }

    /**
     * Mass Upload IL2 기존 Measure — 4개 정보 필드 변경(UPDATE_INFO) 이력 커맨드.
     * 변경 여부 플래그를 before/after 비교로 세팅하며, measure_log 적재 시 version max+1 대상 여부 판단에도 쓰인다.
     */
    public static NodeMeasureHistoryChangeCommand fromMassUploadUpdateInfo(NodeMeasure after, NodeMeasure before) {
        NodeMeasureHistoryChangeCommand c = from(after);
        c.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_INFO.getCode());
        c.setIsChangedDescription(!Objects.equals(before.getDescription(), after.getDescription()));
        c.setIsChangedMeasureFrequencyCode(!Objects.equals(before.getMeasureFrequencyCode(), after.getMeasureFrequencyCode()));
        c.setIsChangedMeasureCustomizedCode(!Objects.equals(before.getMeasureCustomizedCode(), after.getMeasureCustomizedCode()));
        c.setIsChangedAssumptionOfMeasure(!Objects.equals(before.getAssumptionOfMeasure(), after.getAssumptionOfMeasure()));
        return c;
    }

    public static NodeMeasureHistoryChangeCommand fromPotentialExecutionSave(NodeMeasure m, String currency) {
        NodeMeasureHistoryChangeCommand c = from(m);
        c.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_INFO.getCode());
        c.setCurrencyCode(currency);
        c.setIsChangedCurrencyCode(!Objects.equals(m.getCurrencyCode(), currency));
        return c;
    }

    public static NodeMeasureHistoryChangeCommand fromIL1TemporarySave(NodeMeasure m, MeasureTemporarySaveHistoryLogCommand command) {
        NodeMeasureHistoryChangeCommand c = from(m);
        c.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.UPDATE_INFO.getCode()); // 또는 TEMPORARY_SAVE 코드가 있다면 그걸로 변경

        c.setDescription(command.getDescription());
        c.setMeasureFrequencyCode(command.getMeasureFrequencyCode());
        c.setMeasureCustomizedCode(command.getMeasureCustomizedCode());
        c.setAssumptionOfMeasure(command.getAssumptionOfMeasure());

        // command에 있는 변경 여부(isChanged)를 그대로 반영
        c.setIsChangedDescription(command.isChangedDescription());
        c.setIsChangedMeasureFrequencyCode(command.isChangedFrequency());
        c.setIsChangedMeasureCustomizedCode(command.isChangedCustomized());
        c.setIsChangedAssumptionOfMeasure(command.isChangedAssumptionOfMeasure());

        // 나머지 필드는 이번 기획의 스코프 밖이므로 false 처리
        c.setIsChangedMeasureLevelCode(false);
        c.setIsChangedMeasureOwnerId(false);
        c.setIsChangedPmoId(false);
        c.setIsChangedModuleControllerId(false);
        c.setIsChangedModuleLeaderId(false);
        c.setIsChangedBoardCoachId(false);
        c.setIsChangedIsActive(false);
        c.setIsChangedMeasureStatusCode(false);
        c.setIsChangedMeasureTypeCode(false);
        return c;
    }
}
