package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureDetailResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureYearRangeResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationMeasureResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureDetailUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureExecutionUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureListUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureRealizationUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureYearRangeUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationMeasureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationUseCase;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/v2/measure/node-measures")
@RequiredArgsConstructor
public class NodeMeasureQueryController {

    private final NodeMeasureListUseCase nodeMeasureListUseCase;
    private final NodeMeasureDetailUseCase nodeMeasureDetailUseCase;
    private final NodeMeasureSpecificationUseCase nodeMeasureSpecificationUseCase;
    private final NodeMeasureSpecificationMeasureUseCase nodeMeasureSpecificationMeasureUseCase;
    private final NodeMeasureExecutionUseCase nodeMeasureExecutionUseCase;
    private final NodeMeasureRealizationUseCase nodeMeasureRealizationUseCase;
    private final NodeMeasureSpecificationHistoryUseCase nodeMeasureSpecificationHistoryUseCase;
    private final NodeMeasureYearRangeUseCase nodeMeasureYearRangeUseCase;

    @GetMapping
    @Operation(summary = "Measure List 조회", description = "")
    public Page<NodeMeasureListResponse> getMeasures(@ModelAttribute NodeMeasureListRequest request) {
        return nodeMeasureListUseCase.getMeasures(request);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Measure 상세조회 (id)", description = "")
    public NodeMeasureDetailResponse getMeasure(@PathVariable Long id,
                                                @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        return nodeMeasureDetailUseCase.getMeasure(id, lang);
    }

    @GetMapping("/{id}/specification")
    @Operation(summary = "Measure 구체화 섹션 조회 (id)", description = "")
    public SpecificationSectionResponse getSpecification(@PathVariable Long id,
                                                         @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        return nodeMeasureSpecificationUseCase.getSpecification(id, lang);
    }

    @GetMapping("/{id}/specification/measure")
    @Operation(summary = "Measure 구체화 섹션 Measure 정보 조회 (id)", description = "")
    public SpecificationMeasureResponse getSpecificationMeasure(@PathVariable Long id,
                                                                @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        return nodeMeasureSpecificationMeasureUseCase.getSpecificationMeasure(id, lang);
    }

    @GetMapping("/{id}/specification/measure-history")
    @Operation(summary = "Measure 구체화 수정 이력 조회 (id)", description = "")
    public Page<SpecificationHistoryItemResponse> getSpecificationHistory(@PathVariable Long id,
                                                                          @RequestParam(name = "lang", defaultValue = "ko") String lang,
                                                                          Pageable pageable) {
        return nodeMeasureSpecificationHistoryUseCase.getHistory(id, lang, pageable);
    }

    @GetMapping("/{id}/execution")
    @Operation(summary = "Measure 실행 섹션 조회 (id)", description = "")
    public ExecutionSectionResponse getExecution(@PathVariable Long id,
                                                 @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        return nodeMeasureExecutionUseCase.getExecution(id, lang);
    }

    @GetMapping("/{id}/realization")
    @Operation(summary = "Measure 수익화 섹션 조회 (id)", description = "")
    public RealizationSectionResponse getRealization(@PathVariable Long id,
                                                     @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        return nodeMeasureRealizationUseCase.getRealization(id, lang);
    }


    @GetMapping("/year-range")
    @Operation(summary = "Measure year range by businessId", description = "")
    public NodeMeasureYearRangeResponse getMeasureYearRange(@RequestParam Long businessId) {
        return nodeMeasureYearRangeUseCase.getYearRange(businessId);
    }

}
