package com.lge.winx.biz.measure.massupload.application;

import com.lge.winx.biz.measure.massupload.api.dto.MassUploadAppliedItemDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadGroupViewDto;
import com.lge.winx.biz.measure.massupload.api.dto.MassUploadNotAppliedItemDto;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadParseResult;
import com.lge.winx.biz.measure.massupload.application.dto.MassUploadValidationResult;
import com.lge.winx.biz.measure.massupload.application.dto.MeasureTaskPotentialDto;
import com.lge.winx.biz.measure.massupload.application.validate.MassUploadValidationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Mass Upload 검증 실행과 그룹 응답(group-v1) 조립을 한 곳에서 호출하기 위한 퍼사드.
 */
@Component
@RequiredArgsConstructor
public class MassUploadValidationOrchestrator {

    private final MassUploadValidationService validationService;
    private final MassUploadGroupResponseAssembler groupResponseAssembler;

    /** 전체 행 검증 (DB 미반영). */
    public MassUploadValidationResult validate(Long nodeBusinessId,
                                               Map<String, MeasureTaskPotentialDto> map,
                                               MassUploadParseResult parseResult) {
        return validationService.validate(nodeBusinessId, map, parseResult);
    }

    /**
     * 행 단위 결과로부터 그룹 뷰를 만든다. 적용 후 tracking_id 보강이 끝난 applied 목록을 넘길 것.
     *
     * @return map이 비어 있으면 null (응답에서 그룹 뷰 생략)
     */
    public MassUploadGroupViewDto buildGroupView(Map<String, MeasureTaskPotentialDto> map,
                                                 List<MassUploadAppliedItemDto> appliedItems,
                                                 List<MassUploadNotAppliedItemDto> notAppliedItems,
                                                 Map<String, Long> groupKeyToNodeMeasureId) {
        if (map == null || map.isEmpty()) {
            return null;
        }
        return groupResponseAssembler.assemble(map, appliedItems, notAppliedItems, groupKeyToNodeMeasureId);
    }
}
