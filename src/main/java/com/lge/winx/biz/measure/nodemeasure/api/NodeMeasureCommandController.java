package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureIl2Request;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryIL1Request;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveTaskExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureIl2SaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL0UseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL1UseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionSaveUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureListCompleteRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureListDropRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SavePotentialExecutionRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveRealizationRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureListCompleteUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureListDropUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureAssumptionAttachmentUploadUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureRealizationSaveUseCase;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/v2/measure/node-measures")
@RequiredArgsConstructor
@Tag(name = "V2 Node measure command", description = "node measure 정보 등록")
public class NodeMeasureCommandController {

    private final NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    private final NodeMeasureTemporarySaveIL0UseCase nodeMeasureTemporarySaveIL0UseCase;
    private final NodeMeasureTemporarySaveIL1UseCase nodeMeasureTemporarySaveIL1UseCase;
    private final NodeMeasureIl2SaveUseCase nodeMeasureIl2SaveUseCase;
    private final TaskExecutionSaveUseCase taskExecutionSaveUseCase;
    private final PotentialExecutionSaveUseCase potentialExecutionSaveUseCase;
    private final NodeMeasureRealizationSaveUseCase nodeMeasureRealizationSaveUseCase;
    private final MeasureListDropUseCase measureListDropUseCase;
    private final MeasureListCompleteUseCase measureListCompleteUseCase;
    private final NodeMeasureAssumptionAttachmentUploadUseCase nodeMeasureAssumptionAttachmentUploadUseCase;

    @PostMapping
    @Operation(summary = "Measure 생성", description = "measure 생성")
    public void create(@RequestBody CreateNodeMeasureRequest request) {
        nodeMeasureCommandUseCase.create(request);
    }

    @PostMapping("/temporary/il0")
    @Operation(summary = "IL0 Measure 임시저장", description = "measure 기본 정보만 임시 저장")
    public BaseResDto<Long> saveTemporaryForIL0(@Valid @RequestBody SaveNodeMeasureTemporaryRequest request) {
        Long id = nodeMeasureTemporarySaveIL0UseCase.saveTemporary(request);
        return BaseResDto.success(id);
    }

    @PostMapping("/temporary/il1")
    @Operation(summary = "IL1 Measure 임시저장", description = "measure + task plan + potential plan 임시 저장")
    public BaseResDto<Long> saveTemporaryForIL1(@Valid @RequestBody SaveNodeMeasureTemporaryIL1Request request) {
        Long id = nodeMeasureTemporarySaveIL1UseCase.saveTemporary(request);
        return BaseResDto.success(id);
    }

    @PostMapping(value = "/attachments/assumptions", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Measure Assumption 첨부파일 업로드", description = "하나의 Measure에 attachment_type_code=02 파일을 다건 저장")
    public BaseResDto<List<Long>> uploadAssumptionAttachments(
            @Parameter(description = "Measure ID", required = true) @RequestParam("measureId") Long measureId,
            @Parameter(description = "첨부파일 목록", required = true) @RequestParam("files") List<MultipartFile> files) {
        return BaseResDto.success(nodeMeasureAssumptionAttachmentUploadUseCase.upload(measureId, files));
    }

    @PostMapping("/save/il2")
    @Operation(summary = "Measure IL2 저장", description = "")
    public void saveExecution(@Valid @RequestBody SaveNodeMeasureIl2Request request) {
        nodeMeasureIl2SaveUseCase.save(request);
    }

    @PostMapping("/save/execution/tasks")
    @Operation(summary = "실행 Task 저장", description = "실행 Task 현황 일괄 저장 (Act/FC 날짜, Status, Action Plan, Issues & Remark 수정)")
    public void saveExecutionTasks(@Valid @RequestBody SaveTaskExecutionRequest request) {
        taskExecutionSaveUseCase.saveTasks(request);
    }

    @PostMapping("/save/execution/potentials")
    @Operation(summary = "실행 Potential 저장", description = "실행 Potential 현황 일괄 저장 (월별 금액 수정)")
    public void saveExecutionPotentials(@Valid @RequestBody SavePotentialExecutionRequest request) {
        potentialExecutionSaveUseCase.savePotentials(request);
    }

    @PostMapping("/save/realization")
    @Operation(summary = "Realization 저장", description = "수익화 코멘트 저장")
    public void saveRealization(@Valid @RequestBody SaveRealizationRequest request) {
        nodeMeasureRealizationSaveUseCase.saveRealization(request);
    }

    @PostMapping("/save/drop")
    @Operation(summary = "Measure Drop", description = "measureIds 목록 전체 검증 후 건별 Drop")
    public void drop(@Valid @RequestBody MeasureListDropRequest request) {
        measureListDropUseCase.drop(request);
    }

    @PostMapping("/save/complete")
    @Operation(summary = "Measure 종료", description = "measureIds 목록 전체 검증 후 건별 종료")
    public void complete(@Valid @RequestBody MeasureListCompleteRequest request) {
        measureListCompleteUseCase.complete(request);
    }
}