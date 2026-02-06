package com.lge.winx.biz.biznodes.api;

import com.lge.winx.biz.biznodes.api.dto.NodeCreateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeCreateResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeSelectOptionResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingContextResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingUpdateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeUpdateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeUpdateResponse;
import com.lge.winx.biz.biznodes.api.mapper.NodeStaffingContextMapper;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeSelectQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingUpdateUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeTreeQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeUpdateUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.shared.logging.LogTraceAop;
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

    @Operation(summary = "노드 트리 조회", description = "특정 사업부의 노드 트리를 조회합니다. "
            + "폴더/모듈/워크스트림/프로젝트/이니셔티브/메저 순서로 구성되며, "
            + "정렬은 알파벳(name) 기준입니다. "
            + "모듈 중 is_tmp=TRUE는 같은 레벨에서 가장 아래로 정렬됩니다.")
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
            description = "노드 담당자(PMO/Module Leader/Module Controller/Board Coach/Measure Owner)를 수정합니다. "
                    + "요청에 businessId를 포함해야 하며, 해당 노드의 businessId와 일치해야 합니다. "
                    + "권한은 Admin/PMO만 허용됩니다. "
                    + "staffing 4명(pmo/module_leader/module_controller/board_coach)은 필수이며 중복될 수 없습니다. "
                    + "노드 타입(type)은 쿼리 파라미터로 전달합니다. "
                    + "measure 타입일 때 measureOwnerId는 필수입니다. "
                    + "measureOwner는 다른 4명과 중복될 수 있습니다.")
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
                request.getBoardCoachId(),
                request.getMeasureOwnerId());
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

}
