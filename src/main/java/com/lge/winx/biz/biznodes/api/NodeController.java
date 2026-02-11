package com.lge.winx.biz.biznodes.api;

import com.lge.winx.biz.biznodes.api.dto.NodeCreateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeCreateResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeDeleteHistoryItemResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeDeleteHistorySearchRequest;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryItemDto;
import com.lge.winx.biz.biznodes.api.dto.NodeDeleteRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeRestoreRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeSelectOptionResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingContextResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingUpdateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeUpdateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeUpdateResponse;
import com.lge.winx.biz.biznodes.api.mapper.NodeStaffingContextMapper;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistorySearchCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeRestoreCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeDeleteHistoryQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeDeleteUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeRestoreUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeSelectQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingUpdateUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeTreeQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeUpdateUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.shared.logging.LogTraceAop;
import com.lge.winx.shared.paging.PageRes;
import com.lge.winx.shared.res.BaseResDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "V2 Biz Nodes", description = "비즈니스 노드 조회/생성 API")
@RestController
@RequestMapping("/v2/nodes")
@RequiredArgsConstructor
@LogTraceAop(printParam = true)
public class NodeController {

    private final NodeTreeQueryUseCase nodeTreeQueryUseCase;
    private final NodeSelectQueryUseCase nodeSelectQueryUseCase;
    private final NodeStaffingContextQueryUseCase nodeStaffingContextQueryUseCase;
    private final NodeStaffingUpdateUseCase nodeStaffingUpdateUseCase;
    private final NodeCreateUseCase nodeCreateUseCase;
    private final NodeUpdateUseCase nodeUpdateUseCase;
    private final NodeDeleteUseCase nodeDeleteUseCase;
    private final NodeRestoreUseCase nodeRestoreUseCase;
    private final NodeDeleteHistoryQueryUseCase nodeDeleteHistoryQueryUseCase;

    @Operation(summary = "노드 트리 조회", description = "특정 사업부의 노드 트리를 조회합니다. "
            + "폴더/모듈/워크스트림/프로젝트/이니셔티브/메저 순서로 구성되며, "
            + "정렬은 알파벳(name) 기준입니다. "
            + "모듈 중 is_tmp=TRUE는 같은 레벨에서 가장 아래로 정렬됩니다. ")
    @GetMapping("/tree")
    public BaseResDto<NodeTreeResponse> getNodeTree(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        return BaseResDto.success(nodeTreeQueryUseCase.getTree(businessId));
    }

    @Operation(summary = "모듈 목록 조회", description = "사업 하위(직접 또는 폴더 하위)의 모듈 목록을 조회합니다. "
            + "정렬은 알파벳(name) 기준입니다.")
    @GetMapping("/modules")
    public BaseResDto<List<NodeSelectOptionResponse>> getModules(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getModules(businessId));
    }

    @Operation(summary = "워크스트림 목록 조회", description = "모듈 하위 워크스트림 목록을 조회합니다. "
            + "정렬은 알파벳(name) 기준입니다.")
    @GetMapping("/workstreams")
    public BaseResDto<List<NodeSelectOptionResponse>> getWorkstreams(
            @Parameter(description = "모듈 ID", example = "1") @RequestParam Long moduleId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getWorkstreams(moduleId));
    }

    @Operation(summary = "프로젝트 목록 조회", description = "워크스트림 하위 프로젝트 목록을 조회합니다. "
            + "정렬은 알파벳(name) 기준입니다.")
    @GetMapping("/projects")
    public BaseResDto<List<NodeSelectOptionResponse>> getProjects(
            @Parameter(description = "워크스트림 ID", example = "1") @RequestParam Long workstreamId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getProjects(workstreamId));
    }

    @Operation(summary = "이니셔티브 목록 조회", description = "워크스트림 또는 프로젝트 하위 이니셔티브 목록을 조회합니다. "
            + "파라미터는 workstreamId 또는 projectId 중 하나만 입력합니다. "
            + "정렬은 알파벳(name) 기준입니다.")
    @GetMapping("/initiatives")
    public BaseResDto<List<NodeSelectOptionResponse>> getInitiatives(
            @Parameter(description = "워크스트림 ID", example = "1") @RequestParam(required = false) Long workstreamId,
            @Parameter(description = "프로젝트 ID", example = "1") @RequestParam(required = false) Long projectId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getInitiatives(workstreamId, projectId));
    }

    @Operation(summary = "노드 담당자 컨텍스트 조회", description = "nodeType과 nodeId로 담당자/경로 정보를 조회합니다. "
            + "후보자는 role 계층(상위 권한이 하위 역할 수행 가능)을 반영해 역할별로 분기됩니다. "
            + "measure인 경우에만 measureOwner 후보가 제공됩니다.")
    @GetMapping("/staffing-context")
    public BaseResDto<NodeStaffingContextResponse> getStaffingContext(
            @Parameter(description = "노드 타입", example = "module") @RequestParam String type,
            @Parameter(description = "노드 ID", example = "1") @RequestParam Long id,
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko") @RequestParam String lang) {
        return BaseResDto.success(
                NodeStaffingContextMapper.toResponse(
                        nodeStaffingContextQueryUseCase.getContext(type, id, lang)));
    }

    @Operation(summary = "노드 담당자 수정",
            description = "노드 담당자(PMO/Module Leader/Module Controller/Board Coach)를 수정합니다. "
                    + "요청에 businessId를 포함해야 하며, 해당 노드의 businessId와 일치해야 합니다. "
                    + "권한은 Admin/PMO만 허용됩니다. "
                    + "staffing 4명(pmo/module_leader/module_controller/board_coach)은 필수이며 중복될 수 없습니다. "
                    + "노드 타입(type)은 쿼리 파라미터로 전달합니다. "
                    + "Measure Owner는 수정 대상이 아닙니다.")
    @PutMapping("/{id}/staffing")
    public BaseResDto<Void> updateStaffing(
            @Parameter(description = "노드 ID", example = "1") @PathVariable Long id,
            @Parameter(description = "노드 타입", example = "module") @RequestParam String type,
            @Valid @RequestBody NodeStaffingUpdateRequest request) {
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검사로 변경
        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                id,
                NodeType.from(type),
                request.getBusinessId(),
                request.getPmoId(),
                request.getModuleLeaderId(),
                request.getModuleControllerId(),
                request.getBoardCoachId());
        nodeStaffingUpdateUseCase.updateStaffing(command);
        return BaseResDto.success(null);
    }

    @Operation(summary = "노드 생성",
            description = "module/workstream/project/initiative/measure 노드를 생성합니다. "
                    + "요청에 businessId를 포함해야 하며, 부모 경로로 산출한 businessId와 일치해야 합니다. "
                    + "권한은 Admin/PMO만 허용됩니다. "
                    + "staffing 4명(pmo/module_leader/module_controller/board_coach)은 필수이며 중복될 수 없습니다. "
                    + "is_tmp는 생성 시 false로 고정됩니다. "
                    + "measure 생성 시 measureOwnerId/moduleId/workstreamId/projectId/initiativeId는 필수입니다.")
    @PostMapping
    public BaseResDto<NodeCreateResponse> createNode(@Valid @RequestBody NodeCreateRequest request) {
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검사로 변경
        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.from(request.getType()),
                request.getName(),
                NodeType.from(request.getParentType()),
                request.getParentId(),
                request.getBusinessId(),
                request.getPmoId(),
                request.getModuleLeaderId(),
                request.getModuleControllerId(),
                request.getBoardCoachId(),
                request.getMeasureOwnerId());
        NodeCreateResult result = nodeCreateUseCase.create(command);
        return BaseResDto.success(new NodeCreateResponse(
                result.getId(),
                result.getType().value(),
                result.getName()));
    }

    @Operation(summary = "노드 수정", description = "module/workstream/project/initiative/measure 노드의 이름을 수정합니다. "
            + "요청에 businessId를 포함해야 하며, 부모 경로로 산출한 businessId와 일치해야 합니다. "
            + "권한은 Admin/PMO만 허용됩니다. "
            + "같은 parent 아래 이름은 유니크해야 합니다. "
            + "is_tmp는 수정할 수 없습니다. "
            + "upd_id/upd_dtm이 갱신됩니다.")
    @PutMapping("/{id}")
    public BaseResDto<NodeUpdateResponse> updateNode(
            @Parameter(description = "노드 ID", example = "1") @PathVariable Long id,
            @RequestBody NodeUpdateRequest request) {
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검사로 변경
        NodeUpdateCommand command = new NodeUpdateCommand(
                id,
                NodeType.from(request.getType()),
                request.getBusinessId(),
                request.getName());
        NodeUpdateResult result = nodeUpdateUseCase.update(command);
        return BaseResDto.success(new NodeUpdateResponse(
                result.getId(),
                result.getType().value(),
                result.getName()));
    }

    @Operation(summary = "노드 삭제",
            description = "module/workstream/project/initiative/folder/measure 노드를 삭제합니다. "
                    + "삭제는 is_active=false 처리이며, 하위 노드도 함께 비활성화됩니다. "
                    + "하위에 활성 Measure가 있으면 삭제할 수 없습니다.")
    @PostMapping("/delete")
    public BaseResDto<Void> deleteNode(@Valid @RequestBody NodeDeleteRequest request) {
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검증으로 변경
        NodeDeleteCommand command = new NodeDeleteCommand(
                NodeType.from(request.getType()),
                request.getId(),
                request.getBusinessId());
        nodeDeleteUseCase.delete(command);
        return BaseResDto.success(null);
    }

    @Operation(summary = "노드 복구",
            description = "삭제 이력(historyId) 목록 기준으로 노드를 복구합니다. "
                    + "선택한 삭제 이력의 detail들을 모두 복구 대상으로 포함합니다. "
                    + "복구는 선택 노드와 필요한 상위 경로만 활성화하며, "
                    + "이미 활성화된 상위 노드는 건너뜁니다. ")
    @PostMapping("/restore")
    public BaseResDto<Void> restoreNode(@Valid @RequestBody NodeRestoreRequest request) {
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검증으로 변경
        NodeRestoreCommand command = new NodeRestoreCommand(
                request.getBusinessId(),
                request.getHistoryIds());
        nodeRestoreUseCase.restore(command);
        return BaseResDto.success(null);
    }

    @Operation(summary = "삭제 히스토리 목록 조회",
            description = "삭제된 항목 복구 팝업에 노출될 히스토리 목록을 조회합니다. "
                    + "히스토리 단위로 조회되며, 각 히스토리 내 detail 중 최상위 계층 노드 정보를 대표로 제공합니다. "
                    + "검색은 노드명 기준 부분일치이며, 삭제일(reg_dtm) 범위를 사용할 수 있습니다. "
                    + "복구 완료(is_rollback=TRUE) 항목은 제외되고, 최신 삭제일 내림차순으로 정렬됩니다. "
                    + "권한은 Admin/PMO만 가능합니다.")
    @PostMapping("/delete-histories/search")
    public BaseResDto<PageRes<List<NodeDeleteHistoryItemResponse>>> searchDeleteHistories(
            @Valid @RequestBody NodeDeleteHistorySearchRequest request) {
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 검증으로 변경
        NodeDeleteHistorySearchCommand command = new NodeDeleteHistorySearchCommand(
                request.getBusinessId(),
                request.getKeyword(),
                request.getStartDate(),
                request.getEndDate(),
                request.getPage(),
                request.getSize());
        PageRes<List<NodeDeleteHistoryItemDto>> result =
                nodeDeleteHistoryQueryUseCase.search(command);
        List<NodeDeleteHistoryItemResponse> content = result.getContent().stream()
                .map(NodeDeleteHistoryItemResponse::from)
                .toList();
        PageRes<List<NodeDeleteHistoryItemResponse>> page = PageRes.<List<NodeDeleteHistoryItemResponse>>builder()
                .content(content)
                .pageInfo(result.getPageInfo())
                .build();
        return BaseResDto.success(page);
    }

}
