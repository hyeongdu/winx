package com.lge.winx.biz.measure.nodemeasure.api;

import com.lge.winx.attachment.application.dto.AttachmentMetadataDto;
import com.lge.winx.attachment.application.port.AttachmentQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureListResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.NodeMeasureSimpleItemResponse;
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
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationMeasureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSpecificationUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureSimpleListUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskExecutionQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionHistoryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureOwnerInfoUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureOwnerInfoResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.MeasureHistorySearchRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.MeasureHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialDetailHistoryResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.TaskHistoryItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureOptionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.NodeMeasureAssumptionAttachmentResponse;
import com.lge.winx.shared.res.BaseResDto;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.common.enums.ExcelUploadTemplate;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureAssumptionAttachmentQueryUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;
import java.util.Objects;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/v2/measure/node-measures")
@RequiredArgsConstructor
@Tag(name = "V2 Node measure query", description = "node measure 정보 조회")
public class NodeMeasureQueryController {

    private final NodeMeasureListUseCase nodeMeasureListUseCase;
    private final NodeMeasureDetailUseCase nodeMeasureDetailUseCase;
    private final NodeMeasureSpecificationUseCase nodeMeasureSpecificationUseCase;
    private final NodeMeasureSpecificationMeasureUseCase nodeMeasureSpecificationMeasureUseCase;
    private final NodeMeasureExecutionUseCase nodeMeasureExecutionUseCase;
    private final NodeMeasureRealizationUseCase nodeMeasureRealizationUseCase;
    private final NodeMeasureSpecificationHistoryUseCase nodeMeasureSpecificationHistoryUseCase;
    private final NodeMeasureYearRangeUseCase nodeMeasureYearRangeUseCase;
    private final NodeMeasureSimpleListUseCase nodeMeasureSimpleListUseCase;
    private final TaskExecutionQueryUseCase taskExecutionQueryUseCase;
    private final TaskExecutionHistoryUseCase taskExecutionHistoryUseCase;
    private final PotentialExecutionQueryUseCase potentialExecutionQueryUseCase;
    private final PotentialExecutionHistoryUseCase potentialExecutionHistoryUseCase;
    private final MeasureHistoryQueryUseCase measureHistoryQueryUseCase;
    private final MeasureOwnerInfoUseCase measureOwnerInfoUseCase;
    private final NodeMeasureAssumptionAttachmentQueryUseCase nodeMeasureAssumptionAttachmentQueryUseCase;
    private final AttachmentQueryUseCase attachmentQueryUseCase;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

    @Operation(
            summary = "Measure Task 등록 엑셀 양식 다운로드",
            description = "Measure Task 업로드용 엑셀 양식을 파일로 다운로드합니다.")
    @GetMapping("/task/template")
    public ResponseEntity<Resource> downloadMeasureTaskUploadTemplate() {
        ExcelUploadTemplate template = ExcelUploadTemplate.MEASURE_TASK_UPLOAD;
        Resource resource = new ClassPathResource(template.classpathPath());
        ContentDisposition contentDisposition = ContentDisposition.attachment()
                .filename(template.getFileName())
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
                .contentType(MediaType.parseMediaType(ExcelUploadTemplate.XLSX_MEDIA_TYPE))
                .body(resource);
    }

    @GetMapping
    @Operation(summary = "Measure List 조회", description = "")
    public Page<NodeMeasureListResponse> getMeasures(@Valid @ModelAttribute NodeMeasureListRequest request) {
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

    @GetMapping("/search/keyword")
    @Operation(summary = "Measure 간단 목록 (id, trackingId, name)", description = "businessId 필수, year·isActive·keyword 선택. keyword 있으면 name 또는 trackingId에 포함된 경우만 반환.")
    public BaseResDto<List<NodeMeasureSimpleItemResponse>> getMeasureByKeyword(
            @Parameter(description = "Business ID", required = true) @RequestParam Long businessId,
            @Parameter(description = "연도 (선택, 해당 연도가 measure의 startYear~endYear에 포함되는 경우만)") @RequestParam(required = false) Integer year,
            @Parameter(description = "사용 여부 (선택, true/false)") @RequestParam(required = false) Boolean isActive,
            @Parameter(description = "검색어 (선택, name 또는 trackingId에 포함된 경우만)") @RequestParam(required = false) String keyword) {
        List<NodeMeasureSimpleItemResponse> result = nodeMeasureSimpleListUseCase.getMeasureByKeyword(businessId, year,
                isActive, keyword);
        return BaseResDto.success(result);
    }

    @GetMapping("/search/options")
    @Operation(summary = "Measure 콤보박스 옵션 조회 (no, trackingId, name)", description = "businessId 조건 없이 전체 활성 Measure 대상.")
    public BaseResDto<List<NodeMeasureOptionResponse>> getMeasureOptions() {
        List<NodeMeasureOptionResponse> result = nodeMeasureSimpleListUseCase.getMeasureOptions();
        return BaseResDto.success(result);
    }

    @GetMapping("/{id}/execution/tasks")
    @Operation(summary = "실행 Task 목록 조회 (id)", description = "실행 Task 현황 조회 - PLAN 날짜 및 Act/FC 날짜 포함")
    public BaseResDto<TaskExecutionSectionResponse> getExecutionTasks(@PathVariable Long id) {
        return BaseResDto.success(taskExecutionQueryUseCase.getTasks(id));
    }

    @GetMapping("/{id}/execution/tasks/history")
    @Operation(
            summary = "실행 Task 수정 이력 조회 (id)",
            description = "실행 Task 수정 이력 페이징 조회. 같은 버전 스냅샷이라도 추적 필드가 바뀐 행(is_changed=true)만 반환한다.")
    public Page<TaskHistoryItemResponse> getExecutionTaskHistory(@PathVariable Long id, Pageable pageable) {
        return taskExecutionHistoryUseCase.getTaskHistory(id, pageable);
    }

    @GetMapping("/{id}/execution/potentials")
    @Operation(summary = "실행 Potential 섹션 조회 (id)", description = "실행 Potential 현황 조회 - Plan 및 Act/FC 목록 포함")
    public BaseResDto<PotentialExecutionSectionResponse> getExecutionPotentials(@PathVariable Long id,
            @RequestParam(name = "lang", defaultValue = "ko") String lang) {
        return BaseResDto.success(potentialExecutionQueryUseCase.getPotentials(id, lang));
    }

    @GetMapping("/{id}/execution/potentials/history")
    @Operation(summary = "실행 Potential 수정 이력 조회 (id)", description = "실행 Potential 수정 이력 페이징 조회")
    public Page<PotentialHistoryItemResponse> getExecutionPotentialHistory(@PathVariable Long id, Pageable pageable) {
        return potentialExecutionHistoryUseCase.getPotentialHistory(id, pageable);
    }

    @GetMapping("/{id}/execution/potentials/history/detail")
    @Operation(summary = "실행 Potential 이력 상세 조회 (potentialId)", description = "특정 Potential ID에 해당하는 버전별 이력 및 상세 목록 조회")
    public BaseResDto<List<PotentialDetailHistoryResponse>> getExecutionPotentialDetailHistory(
            @Parameter(description = "Potential ID", required = true) @RequestParam Long potentialId) {
        return BaseResDto.success(potentialExecutionHistoryUseCase.getPotentialDetailHistory(potentialId));
    }

    @GetMapping("/{id}/execution/potentials/history/by-version")
    @Operation(
            summary = "실행 Potential 이력 상세 조회 (nodeMeasureId + version)",
            description = "path의 id는 nodeMeasureId. 해당 measure의 주어진 이력 버전에 캡처된 모든 Potential(계정)의 헤더·연도별 상세를 반환한다.")
    public BaseResDto<List<PotentialDetailHistoryResponse>> getExecutionPotentialHistoryByVersion(
            @Parameter(description = "node measure ID", required = true) @PathVariable Long id,
            @Parameter(description = "이력 버전 번호", required = true) @RequestParam int version) {
        return BaseResDto.success(
                potentialExecutionHistoryUseCase.getPotentialHistoryDetailByNodeMeasureAndVersion(id, version));
    }

    @GetMapping("/{id}/attachments/assumptions")
    @Operation(summary = "Measure assumption 첨부파일 목록 조회", description = "attachment_type_code=02 첨부파일 목록을 반환")
    public BaseResDto<List<NodeMeasureAssumptionAttachmentResponse>> getAssumptionAttachments(
            @Parameter(description = "Measure ID", required = true) @PathVariable Long id) {
        return BaseResDto.success(nodeMeasureAssumptionAttachmentQueryUseCase.getAssumptionAttachments(id));
    }

    @GetMapping("/{id}/attachments/assumptions/{attachmentId}")
    @Operation(summary = "Measure assumption 첨부파일 다운로드", description = "attachment_type_code=02 첨부파일 단건 다운로드")
    public ResponseEntity<Resource> downloadAssumptionAttachment(
            @Parameter(description = "Measure ID", required = true) @PathVariable Long id,
            @Parameter(description = "첨부 ID", required = true) @PathVariable Long attachmentId) {
        AttachmentMetadataDto metadata = attachmentQueryUseCase.findActiveById(attachmentId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND));

        if (!Objects.equals(metadata.refId(), id)
                || !Objects.equals(metadata.attachTypeCode(), AttachmentTypeCode.ASSUMPTION_OF_MEASURE.getCode())) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_NOT_FOUND);
        }

        NodeMeasure measure = nodeMeasureQueryPort
                .findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));
        measureSecurityContentAccessEnsureUseCase.ensureCurrentUserMayViewMeasureData(
                measure.getNodeBusinessId(), measure.getId());

        Resource resource = attachmentQueryUseCase.loadActiveResourceById(attachmentId);
        return ResponseEntity.ok()
                .contentType(resolveMediaType(metadata.originalFilename()))
                .body(resource);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "Measure Log 페이징 조회  ", description = "기본정보, 실행(Task, Potential 등) 등 Measure의 모든 변경 이력을 통합 조회")
    public Page<MeasureHistoryItemResponse> getMeasureHistory(
            @PathVariable Long id,
            @Valid @ModelAttribute MeasureHistorySearchRequest request,
            Pageable pageable) {
        return measureHistoryQueryUseCase.getMeasureHistory(id, request, pageable);
    }

    @GetMapping("/owner-info")
    @Operation(summary = "Measure Owner 부서/법인 정보 조회", description = "measureOwnerId로 유저의 department 및 legalEntity 정보 조회")
    public BaseResDto<MeasureOwnerInfoResponse> getMeasureOwnerInfo(
            @Parameter(description = "Measure Owner ID", required = true) @RequestParam Long measureOwnerId) {
        return BaseResDto.success(measureOwnerInfoUseCase.getOwnerInfo(measureOwnerId));
    }

    private MediaType resolveMediaType(String fileName) {
        return MediaTypeFactory.getMediaType(fileName).orElse(MediaType.APPLICATION_OCTET_STREAM);
    }

}
