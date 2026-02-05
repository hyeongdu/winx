package com.lge.winx.biz.biznodes.api;

import com.lge.winx.biz.biznodes.api.dto.NodeCreateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeCreateResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeSelectOptionResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingContextResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.api.mapper.NodeStaffingContextMapper;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeSelectQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeTreeQueryUseCase;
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
import org.springframework.web.bind.annotation.PostMapping;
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
    private final NodeCreateUseCase nodeCreateUseCase;

    @Operation(summary = "노드 트리 조회", description = "특정 사업부의 노드 트리를 조회합니다.")
    @GetMapping("/tree")
    public BaseResDto<NodeTreeResponse> getNodeTree(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        return BaseResDto.success(nodeTreeQueryUseCase.getTree(businessId));
    }

    @Operation(summary = "모듈 목록 조회", description = "사업 하위 모듈 목록을 조회합니다.")
    @GetMapping("/modules")
    public BaseResDto<List<NodeSelectOptionResponse>> getModules(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getModules(businessId));
    }

    @Operation(summary = "워크스트림 목록 조회", description = "모듈 하위 워크스트림 목록을 조회합니다.")
    @GetMapping("/workstreams")
    public BaseResDto<List<NodeSelectOptionResponse>> getWorkstreams(
            @Parameter(description = "모듈 ID", example = "1") @RequestParam Long moduleId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getWorkstreams(moduleId));
    }

    @Operation(summary = "프로젝트 목록 조회", description = "워크스트림 하위 프로젝트 목록을 조회합니다.")
    @GetMapping("/projects")
    public BaseResDto<List<NodeSelectOptionResponse>> getProjects(
            @Parameter(description = "워크스트림 ID", example = "1") @RequestParam Long workstreamId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getProjects(workstreamId));
    }

    @Operation(summary = "이니셔티브 목록 조회",
            description = "워크스트림 또는 프로젝트 하위 이니셔티브 목록을 조회합니다. (파라미터는 둘 중 하나만 입력)")
    @GetMapping("/initiatives")
    public BaseResDto<List<NodeSelectOptionResponse>> getInitiatives(
            @Parameter(description = "워크스트림 ID", example = "1") @RequestParam(required = false) Long workstreamId,
            @Parameter(description = "프로젝트 ID", example = "1") @RequestParam(required = false) Long projectId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getInitiatives(workstreamId, projectId));
    }

    @Operation(summary = "노드 담당자 컨텍스트 조회", description = "nodeType과 nodeId로 담당자/후보/경로 정보를 조회합니다.")
    @GetMapping("/staffing-context")
    public BaseResDto<NodeStaffingContextResponse> getStaffingContext(
            @Parameter(description = "노드 타입", example = "module") @RequestParam String type,
            @Parameter(description = "노드 ID", example = "1") @RequestParam Long id,
            @Parameter(description = "언어 (ko: 한글, en: 영문)", example = "ko") @RequestParam String lang) {
        return BaseResDto.success(
                NodeStaffingContextMapper.toResponse(
                        nodeStaffingContextQueryUseCase.getContext(type, id, lang)));
    }

    @Operation(summary = "노드 생성",
            description = "module/workstream/project/initiative 노드를 등록합니다.")
    @PostMapping
    public BaseResDto<NodeCreateResponse> createNode(@Valid @RequestBody NodeCreateRequest request) {
        // TODO: Spring Security 적용 후 @PreAuthorize 기반 권한 분기로 변경
        NodeCreateCommand command = new NodeCreateCommand(
                NodeType.from(request.getType()),
                request.getName(),
                NodeType.from(request.getParentType()),
                request.getParentId(),
                request.getBusinessId(),
                request.getPmoId(),
                request.getModuleLeaderId(),
                request.getModuleControllerId(),
                request.getBoardCoachId());
        NodeCreateResult result = nodeCreateUseCase.create(command);
        return BaseResDto.success(new NodeCreateResponse(
                result.getId(),
                result.getType().value(),
                result.getName()));
    }
}
