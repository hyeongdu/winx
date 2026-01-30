package com.lge.winx.biz.measure.approval.persistence.adapter;

import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.persistence.port.GetMeasureLevelCodePort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureJpaRepository;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class GetMeasureLevelCodeAdapter implements GetMeasureLevelCodePort {

    private final NodeMeasureJpaRepository nodeMeasureJpaRepository;

    @Override
    public Optional<String> getMeasureLevelCodeByNodeMeasureId(Long nodeMeasureId) {
        return nodeMeasureJpaRepository.findById(nodeMeasureId)
                .map(NodeMeasure::getMeasureLevelCode);
    }

    @Override
    public Optional<Long> getNodeMeasureIdByInitiativeId(Long initiativeId) {
        return nodeMeasureJpaRepository.findFirstByNodeInitiativeIdOrderByIdAsc(initiativeId)
                .map(NodeMeasure::getId);
    }

    @Override
    public Optional<NodeMeasureDto> getNodeMeasureById(Long nodeMeasureId) {
        return nodeMeasureJpaRepository.findById(nodeMeasureId)
                .map(this::toNodeMeasureDto);
    }

    private NodeMeasureDto toNodeMeasureDto(NodeMeasure e) {
        return NodeMeasureDto.builder()
                .id(e.getId())
                .nodeBusinessId(e.getNodeBusinessId())
                .trackingId(e.getTrackingId())
                .name(e.getName())
                .description(e.getDescription())
                .measureLevelCode(e.getMeasureLevelCode())
                .nodeInitiativeId(e.getNodeInitiativeId())
                .measureTypeCode(e.getMeasureTypeCode())
                .measureLegalEntityCode(e.getMeasureLegalEntityCode())
                .measureCostCenterCode(e.getMeasureCostCenterCode())
                .measureAccountCode(e.getMeasureAccountCode())
                .measureOwnerId(e.getMeasureOwnerId())
                .pmoId(e.getPmoId())
                .moduleLeaderId(e.getModuleLeaderId())
                .moduleControllerId(e.getModuleControllerId())
                .boardCoachId(e.getBoardCoachId())
                .measureStatusCode(e.getMeasureStatusCode())
                .measureFrequencyCode(e.getMeasureFrequencyCode())
                .measureCustomizedCode(e.getMeasureCustomizedCode())
                .assumptionOfMeasure(e.getAssumptionOfMeasure())
                .startYear(e.getStartYear())
                .endYear(e.getEndYear())
                .isActive(e.getIsActive())
                .regId(e.getRegId())
                .regDtm(e.getRegDtm())
                .updId(e.getUpdId())
                .updDtm(e.getUpdDtm())
                .build();
    }
}

