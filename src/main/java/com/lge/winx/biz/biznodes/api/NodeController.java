package com.lge.winx.biz.biznodes.api;

import com.lge.winx.biz.biznodes.api.dto.NodePermanentDeleteRequest;
import com.lge.winx.biz.biznodes.api.dto.ModuleMeasureTypesResponse;
import com.lge.winx.biz.biznodes.api.dto.MeasurePreOpenDeleteRequest;
import com.lge.winx.biz.biznodes.api.dto.MeasurePreOpenDeleteResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeCreateModuleRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeCreateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeCreateResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeDeleteHistoryItemResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeDeleteHistorySearchRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeDeleteRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeModuleUpdateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeMoveRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeRestoreRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeSelectOptionResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingContextResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingUpdateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeUpdateRequest;
import com.lge.winx.biz.biznodes.api.dto.NodeUpdateResponse;
import com.lge.winx.biz.biznodes.api.mapper.NodeStaffingContextMapper;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateModuleCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistoryItemDto;
import com.lge.winx.biz.biznodes.application.dto.NodeDeleteHistorySearchCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeModuleUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeMoveCommand;
import com.lge.winx.biz.biznodes.application.dto.NodePermanentDeleteCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeRestoreCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.application.port.NodePermanentDeleteUseCase;
import com.lge.winx.biz.biznodes.application.port.ModuleMeasureTypeQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.MeasurePreOpenDeleteUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeModuleCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeModuleUpdateUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeDeleteHistoryQueryUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeDeleteUseCase;
import com.lge.winx.biz.biznodes.application.port.NodeMoveUseCase;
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
    private final ModuleMeasureTypeQueryUseCase moduleMeasureTypeQueryUseCase;
    private final NodeStaffingContextQueryUseCase nodeStaffingContextQueryUseCase;
    private final NodeStaffingUpdateUseCase nodeStaffingUpdateUseCase;
    private final NodeCreateUseCase nodeCreateUseCase;
    private final NodeModuleCreateUseCase nodeModuleCreateUseCase;
    private final NodeModuleUpdateUseCase nodeModuleUpdateUseCase;
    private final NodeUpdateUseCase nodeUpdateUseCase;
    private final NodeDeleteUseCase nodeDeleteUseCase;
    private final MeasurePreOpenDeleteUseCase measurePreOpenDeleteUseCase;
    private final NodeMoveUseCase nodeMoveUseCase;
    private final NodeRestoreUseCase nodeRestoreUseCase;
    private final NodeDeleteHistoryQueryUseCase nodeDeleteHistoryQueryUseCase;
    private final NodePermanentDeleteUseCase nodePermanentDeleteUseCase;

    @Operation(summary = "노드 트리 조회", description = "특정 사업부의 노드 트리를 조회합니다. "
            + "상위 노드(folder/module/workstream/project/initiative)는 사업부 기준 전체 노출됩니다. "
            + "하위 measure만 요청 연도(year)가 start_year~end_year 범위에 포함되는 항목으로 필터링되어 노출됩니다. "
            + "정렬은 이름(name) 기준이며, 모듈의 is_tmp=TRUE는 동일 레벨에서 하단 배치됩니다. "
            + "business(root) 노드의 measureCount는 is_tmp=TRUE 모듈 하위 measure 개수를 제외한 값입니다.")
    @GetMapping("/tree")
    public BaseResDto<NodeTreeResponse> getNodeTree(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId,
            @Parameter(description = "조회 연도", example = "2026") @RequestParam Integer year) {
        return BaseResDto.success(nodeTreeQueryUseCase.getTree(businessId, year));
    }

    @Operation(summary = "모듈 목록 조회", description = "사업 하위(직접 또는 폴더 하위)의 모듈 목록을 조회합니다. "
            + "정렬은 알파벳(name) 기준입니다.")
    @GetMapping("/modules")
    public BaseResDto<List<NodeSelectOptionResponse>> getModules(
            @Parameter(description = "사업 ID", example = "1") @RequestParam Long businessId) {
        return BaseResDto.success(nodeSelectQueryUseCase.getModules(businessId));
    }

    @Operation(summary = "모듈 Measure Type 매핑 조회",
            description = "module_measure_type에 저장된 해당 모듈의 Measure Type을 코드·표시명으로 조회합니다. "
                    + "lang은 ko(국문 name)·en(영문 name_en, 없으면 국문) 등 staffing-context와 동일한 취지로 사용합니다. "
                    + "해당 모듈 ID가 없으면 data는 null 입니다(에러 아님).")
    @GetMapping("/modules/measure-types")
    public BaseResDto<ModuleMeasureTypesResponse> getModuleMeasureTypes(
            @Parameter(description = "모듈 ID", example = "1") @RequestParam Long moduleId,
            @Parameter(description = "언어 (ko: 국문, en: 영문)", example = "ko") @RequestParam String lang) {
        return BaseResDto.success(moduleMeasureTypeQueryUseCase.getModuleMeasureTypes(moduleId, lang));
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
            + "후보자는 role 계층(상위 권한이 하위 역할 수행 가능)을 반영하여 역할별로 분기됩니다. "
            + "measure의 경우에만 measureOwner 후보가 제공됩니다.")
    @GetMapping("/staffing-context")
    public BaseResDto<NodeStaffingContextResponse> getStaffingContext(
            @Parameter(description = "노드 타입", example = "module") @RequestParam String type,
            @Parameter(description = "노드 ID", example = "1") @RequestParam Long id,
            @Parameter(description = "언어 (ko: 국문, en: 영문)", example = "ko") @RequestParam String lang) {
        return BaseResDto.success(
                NodeStaffingContextMapper.toResponse(
                        nodeStaffingContextQueryUseCase.getContext(type, id, lang)));
    }

    @Operation(summary = "노드 담당자 수정",
            description = "노드 담당자(PMO/Module Leader/Module Controller/Board Coach)를 수정합니다. "
                    + "요청은 businessId를 포함해야 하고, 해당 노드의 businessId와 일치해야 합니다. "
                    + "권한은 Admin/PMO만 허용됩니다. "
                    + "staffing 4명(pmo/module_leader/module_controller/board_coach)은 필수이고 중복될 수 없습니다. "
                    + "노드 타입(type)은 쿼리 파라미터로 전달됩니다. "
                    + "Measure Owner는 수정 대상이 아닙니다.")
    @PutMapping("/{id}/staffing")
    public BaseResDto<Void> updateStaffing(
            @Parameter(description = "노드 ID", example = "1") @PathVariable Long id,
            @Parameter(description = "노드 타입", example = "module") @RequestParam String type,
            @Valid @RequestBody NodeStaffingUpdateRequest request) {
        NodeStaffingUpdateCommand command = new NodeStaffingUpdateCommand(
                id,
                NodeType.from(type),
                request.getBusinessId(),
                request.getIsAuthInheritanceDetached(),
                request.getPmoId(),
                request.getModuleLeaderId(),
                request.getModuleControllerId(),
                request.getBoardCoachId());
        nodeStaffingUpdateUseCase.updateStaffing(command);
        return BaseResDto.success(null);
    }

    @Operation(summary = "노드 생성",
            description = "module/workstream/project/initiative/measure 노드를 생성합니다. "
                    + "요청은 businessId를 포함해야 하고, 부모 경로로 도출한 businessId와 일치해야 합니다. "
                    + "권한은 Admin/PMO만 허용됩니다. "
                    + "staffing 4명(pmo/module_leader/module_controller/board_coach)은 필수이고 중복될 수 없습니다. "
                    + "is_tmp는 생성 시 false로 고정됩니다. "
                    + "measure 생성 시 measureOwnerId/moduleId/workstreamId/projectId/initiativeId는 필수입니다.")
    @PostMapping
    public BaseResDto<NodeCreateResponse> createNode(@Valid @RequestBody NodeCreateRequest request) {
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
                request.getIsAuthInheritanceDetached(),
                request.getMeasureOwnerId());
        NodeCreateResult result = nodeCreateUseCase.create(command);
        return BaseResDto.success(new NodeCreateResponse(
                result.getId(),
                result.getType().value(),
                result.getName()));
    }

    @Operation(summary = "모듈 생성",
            description = "모듈 노드만 생성합니다(노드 타입은 경로·서버에서 module 로 고정). "
                    + "부모는 항상 요청 businessId에 해당하는 사업 직속(node_folder_id 없음)입니다. "
                    + "폴더 하위 모듈은 POST /v2/nodes 에 type=module, parentType=folder, parentId=폴더ID 로 생성합니다. "
                    + "measureTypeCodes는 필수이며 최소 1개 이상 전달해야 하고, 생성된 모듈 ID로 module_measure_type에 매핑을 저장합니다. "
                    + "staffing·권한 규칙은 POST /v2/nodes 의 module 과 동일합니다.")
    @PostMapping("/modules")
    public BaseResDto<NodeCreateResponse> createModule(@Valid @RequestBody NodeCreateModuleRequest request) {
        NodeCreateModuleCommand command = NodeCreateModuleCommand.builder()
                .name(request.getName())
                .businessId(request.getBusinessId())
                .pmoId(request.getPmoId())
                .moduleLeaderId(request.getModuleLeaderId())
                .moduleControllerId(request.getModuleControllerId())
                .boardCoachId(request.getBoardCoachId())
                .measureTypeCodes(request.getMeasureTypeCodes())
                .build();
        NodeCreateResult result = nodeModuleCreateUseCase.create(command);
        return BaseResDto.success(new NodeCreateResponse(
                result.getId(),
                result.getType().value(),
                result.getName()));
    }

    @Operation(summary = "모듈 수정",
            description = "모듈 이름과 module_measure_type 매핑을 한 요청에서 처리합니다(노드 타입은 경로·서버에서 module 로 고정). "
                    + "이름이 DB와 동일하면 node_module 갱신을 생략합니다. "
                    + "measureTypeCodes는 필수이며 최소 1개 이상 전달해야 하고, 해당 코드 집합으로 매핑을 전체 동기화합니다. "
                    + "요청에 없는 기존 매핑 행은 삭제합니다. "
                    + "권한·businessId·이름 중복 규칙은 PUT /v2/nodes/{id} 의 module 과 동일합니다.")
    @PutMapping("/modules/{id}")
    public BaseResDto<NodeUpdateResponse> updateModule(
            @Parameter(description = "모듈 ID", example = "1") @PathVariable Long id,
            @Valid @RequestBody NodeModuleUpdateRequest request) {
        NodeModuleUpdateCommand command = NodeModuleUpdateCommand.builder()
                .id(id)
                .businessId(request.getBusinessId())
                .name(request.getName())
                .measureTypeCodes(request.getMeasureTypeCodes())
                .build();
        NodeUpdateResult result = nodeModuleUpdateUseCase.update(command);
        return BaseResDto.success(new NodeUpdateResponse(
                result.getId(),
                result.getType().value(),
                result.getName()));
    }

    @Operation(summary = "노드 수정", description = "module/workstream/project/initiative/measure 노드의 이름을 수정합니다. "
            + "요청은 businessId를 포함해야 하고, 부모 경로로 도출한 businessId와 일치해야 합니다. "
            + "권한은 Admin/PMO만 허용됩니다. "
            + "같은 parent 아래 이름은 중복될 수 없습니다. "
            + "is_tmp는 수정할 수 없습니다. "
            + "upd_id/upd_dtm은 갱신됩니다.")
    @PutMapping("/{id}")
    public BaseResDto<NodeUpdateResponse> updateNode(
            @Parameter(description = "노드 ID", example = "1") @PathVariable Long id,
            @RequestBody NodeUpdateRequest request) {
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
        NodeDeleteCommand command = new NodeDeleteCommand(
                NodeType.from(request.getType()),
                request.getId(),
                request.getBusinessId());
        nodeDeleteUseCase.delete(command);
        return BaseResDto.success(null);
    }

    @Operation(summary = "Initiative 하위 Measure 일괄 임시 삭제",
            description = "정식 오픈 전 운영 데이터 정리용 임시 API입니다. "
                    + "특정 initiative 하위의 활성 Measure를 복원 이력 없이 일괄 soft delete 처리합니다. "
                    + "각 Measure는 is_active=false 로 변경되고, 이름은 기존 이름 뒤에 __DELETED__{uuid8자리} suffix 를 붙여 "
                    + "동일 이름 Measure를 다시 생성할 수 있도록 처리합니다. "
                    + "measure_potential 등 하위 데이터는 함께 삭제하지 않으며, upd_id/upd_dtm 만 갱신합니다. "
                    + "권한은 기존 노드 삭제와 동일한 NODE_TREE_DELETE 권한을 사용합니다.")
    @PostMapping("/initiatives/{initiativeId}/measures/pre-open-delete")
    public BaseResDto<MeasurePreOpenDeleteResponse> preOpenDeleteMeasures(
            @Parameter(description = "이니셔티브 ID", example = "1") @PathVariable Long initiativeId,
            @Valid @RequestBody MeasurePreOpenDeleteRequest request) {
        int deletedCount = measurePreOpenDeleteUseCase.delete(request.getBusinessId(), initiativeId);
        return BaseResDto.success(new MeasurePreOpenDeleteResponse(deletedCount));
    }

    @Operation(summary = "노드 이동",
            description = "노드 이동(Drag & Drop) API입니다. "
                    + "동일 사업(business) 내에서만 이동 가능하며, businessId 자체가 변경되는 이동은 허용하지 않습니다. "
                    + "이동 허용 매트릭스는 다음과 같습니다: "
                    + "module -> business|folder, "
                    + "workstream -> module, "
                    + "project -> workstream, "
                    + "initiative -> workstream|project, "
                    + "measure -> initiative. "
                    + "is_tmp=true 노드는 이동할 수 없습니다(단, measure는 is_tmp 컬럼이 없음). "
                    + "소스 노드가 비활성(is_active=false)이거나 대상 부모가 비활성(is_active=false)이면 이동할 수 없습니다. "
                    + "소스/대상 부모/businessId는 모두 동일 business여야 합니다. "
                    + "동일 부모로 이동 요청은 no-op으로 처리되며 성공 응답을 반환합니다(실제 변경 없음). "
                    + "이름 중복 규칙은 기존 생성/수정 규칙과 동일하게 적용되며, 이동 대상 노드 기준으로만 검증합니다. "
                    + "실제 DB 변경은 이동 대상 노드의 부모 FK 및 수정자/수정일시만 갱신합니다. "
                    + "상위 노드 이동 시 하위 구조는 FK 체인에 의해 함께 이동됩니다. "
                    + "Measure 이력(node_measure_history)은 measure의 initiative/module 값이 실제 변경된 경우에만 기록합니다. "
                    + "module의 folder/business 직속 변경은 measure initiative/module 값 변경이 없으므로 이력을 남기지 않습니다. "
                    + "권한은 Admin/PMO만 허용하며, 단일 트랜잭션으로 처리합니다.")
    @PostMapping("/move")
    public BaseResDto<Void> moveNode(@Valid @RequestBody NodeMoveRequest request) {
        NodeMoveCommand command = new NodeMoveCommand(
                request.getBusinessId(),
                NodeType.from(request.getNodeType()),
                request.getNodeId(),
                NodeType.from(request.getToParentType()),
                request.getToParentId());
        nodeMoveUseCase.move(command);
        return BaseResDto.success(null);
    }

    @Operation(summary = "노드 복구",
           description = "삭제 이력(historyId) 목록 기준으로 노드를 복구합니다. "
                    + "선택한 삭제 이력의 detail들을 모두 복구 대상으로 포함합니다. "
                    + "복구에 필요한 상위 노드가 이미 활성 상태이거나 함께 선택한 historyId에 포함된 경우에만 복구할 수 있습니다. "
                    + "필요한 상위 노드의 삭제 이력이 선택되지 않으면 복구가 실패하며, 함께 선택해야 할 historyId를 안내합니다.")

    @PostMapping("/restore")
    public BaseResDto<Void> restoreNode(@Valid @RequestBody NodeRestoreRequest request) {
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
    @Operation(summary = "노드 영구삭제",
            description = "삭제 히스토리 조회 API를 통해 얻은 목록에서 선택한 삭제 이력(historyId)들을 기준으로 노드를 영구삭제합니다. "
                    + "하위 노드 중 영구삭제되지 않고 히스토리에 '복구 가능' 상태(is_rollback=false)로 남아있는 것이 있다면 보수적 정책에 의해 삭제가 실패합니다. "
                    + "이때는 하위 노드를 먼저 영구삭제하도록 안내되어야 합니다. "
                    + "성공 시 노드명은 __DELETED__{uuid8} 포맷으로 변경되고 관련 히스토리는 물리 삭제됩니다.")
    @PostMapping("/permanent-delete")
    public BaseResDto<Void> permanentDeleteNodes(@Valid @RequestBody NodePermanentDeleteRequest request) {
        NodePermanentDeleteCommand command = new NodePermanentDeleteCommand(
                request.getBusinessId(),
                request.getHistoryIds());
        nodePermanentDeleteUseCase.permanentDelete(command);
        return BaseResDto.success(null);
    }

}
