package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.application.dto.CodeNameDto;
import com.lge.winx.biz.biznodes.application.dto.NodePathDto;
import com.lge.winx.biz.biznodes.application.dto.NodePathItemDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingCandidatesDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingDto;
import com.lge.winx.biz.biznodes.application.dto.StaffingUserDto;
import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.port.NodeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeStaffingContextQueryService implements NodeStaffingContextQueryUseCase {

    private static final String GROUP_DEPARTMENT = "department_code";
    private static final String GROUP_POSITION = "position_code";
    // 역할 최소 등급
    private static final int MIN_BOARD_COACH = 1;
    private static final int MIN_MEASURE_OWNER = 2;
    private static final int MIN_MEASURE_CONTROLLER = 3;
    private static final int MIN_MODULE_LEADER = 4;
    private static final int MIN_PMO = 5;

    private final NodeContextQueryPort nodeContextQueryPort;
    private final NodeStaffingUserQueryPort nodeStaffingUserQueryPort;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

    @Override
    public NodeStaffingContextDto getContext(String nodeType, Long nodeId, String lang) {
        NodeType type = NodeType.from(nodeType);
        if (nodeId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "nodeId is required.");
        }

        log.info("===> [StaffingContext] type={}, id={}, lang={}", nodeType, nodeId, lang);

        // 요청한 노드의 전체 경로와, 담당자 id를 조회
        NodeContextDto context = loadNodeContext(type, nodeId);

        // 요청한 노드의 business id를 조회 (사업범위로 제한하여 담당 후보자 조회를 위해)
        Long businessId = context.getBusinessId();
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                    "Business not found for node: " + nodeId);
        }

        log.info("===> [StaffingContext] businessId={}, path={}",
                businessId,
                String.format("b=%s f=%s m=%s w=%s p=%s i=%s m=%s",
                        context.getBusinessId(),
                        context.getFolderId(),
                        context.getModuleId(),
                        context.getWorkstreamId(),
                        context.getProjectId(),
                        context.getInitiativeId(),
                        context.getMeasureId()));

        // 요청한 노드의 담당자의 user 상세정보 DB에서 가지고 오기 (사업범위 + is_active 검사)
        List<Long> staffingUserIds = context.getStaffingUserIds();
        Map<Long, UserStaffingDto> staffingUserById = toUserMap(
                nodeStaffingUserQueryPort.findUsersByBusinessIdAndUserIds(businessId, staffingUserIds));

        // 요청한 노드의 담당 후보자 user 상세정보 목록 DB에서 가지고 오기 (해당 사업, isActive, roleCode가 null이 아닌
        // 것)
        List<UserStaffingDto> candidates = nodeStaffingUserQueryPort.findCandidatesByBusinessId(businessId);

        log.info("===> [StaffingContext] staffingIds={}, candidates={}",
                staffingUserIds.size(), candidates.size());

        // come_code 부서/직급 코드를 DB에서 가져와서 map으로 만들기
        CodeMaps codeMaps = loadCodeMaps(lang);

        // 노드의 담당자 정보를 응답으로 변환
        NodeStaffingDto staffing = buildStaffingResponse(context, staffingUserById, codeMaps);

        // 후보자 정보를 1회 변환한 뒤 역할별로 필터링
        Map<Long, StaffingUserDto> candidateById = candidates.stream()
                .map(dto -> toStaffingUserResponse(dto, codeMaps))
                .collect(Collectors.toMap(StaffingUserDto::getId, v -> v, (a, b) -> a));

        List<StaffingUserDto> boardCoachCandidates = filterCandidatesByMinRank(candidates, candidateById,
                MIN_BOARD_COACH);
        List<StaffingUserDto> measureOwnerCandidates = (type == NodeType.MEASURE) // MEASURE 노드의 경우만 후보자 조회
                ? filterCandidatesByMinRank(candidates, candidateById, MIN_MEASURE_OWNER)
                : List.of();
        List<StaffingUserDto> measureControllerCandidates = filterCandidatesByMinRank(candidates, candidateById,
                MIN_MEASURE_CONTROLLER);
        List<StaffingUserDto> moduleLeaderCandidates = filterCandidatesByMinRank(candidates, candidateById,
                MIN_MODULE_LEADER);
        List<StaffingUserDto> pmoCandidates = filterCandidatesByMinRank(candidates, candidateById, MIN_PMO);
        NodeStaffingCandidatesDto candidateWrapper = new NodeStaffingCandidatesDto();
        candidateWrapper.setPmo(pmoCandidates);
        candidateWrapper.setModuleLeader(moduleLeaderCandidates);
        candidateWrapper.setModuleController(measureControllerCandidates);
        candidateWrapper.setBoardCoach(boardCoachCandidates);
        candidateWrapper.setMeasureOwner(measureOwnerCandidates);

        log.info("===> [StaffingContext] counts pmo={}, leader={}, controller={}, coach={}, owner={}",
                pmoCandidates.size(),
                moduleLeaderCandidates.size(),
                measureControllerCandidates.size(),
                boardCoachCandidates.size(),
                measureOwnerCandidates.size());

        return new NodeStaffingContextDto(
                type.value(),
                nodeId,
                resolveNodeName(type, context),
                buildPathResponse(context),
                staffing,
                candidateWrapper);
    }

    private NodeContextDto loadNodeContext(NodeType nodeType, Long nodeId) {
        Optional<NodeContextDto> context = switch (nodeType) {
            case MODULE -> nodeContextQueryPort.findModuleContext(nodeId);
            case WORKSTREAM -> nodeContextQueryPort.findWorkstreamContext(nodeId);
            case PROJECT -> nodeContextQueryPort.findProjectContext(nodeId);
            case INITIATIVE -> nodeContextQueryPort.findInitiativeContext(nodeId);
            case MEASURE -> nodeContextQueryPort.findMeasureContext(nodeId);
            default -> throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "Unsupported nodeType: " + nodeType.value());
        };
        if (context.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    nodeType.value() + " not found: " + nodeId);
        }
        return context.get();
    }

    private Map<Long, UserStaffingDto> toUserMap(List<UserStaffingDto> users) {
        Map<Long, UserStaffingDto> map = new HashMap<>();
        for (UserStaffingDto user : users) {
            map.put(user.getUserId(), user);
        }
        return map;
    }

    private CodeMaps loadCodeMaps(String lang) {
        Map<String, CodeNameDto> departmentMap = loadComCodeMap(GROUP_DEPARTMENT, lang);
        Map<String, CodeNameDto> positionMap = loadComCodeMap(GROUP_POSITION, lang);
        return new CodeMaps(departmentMap, positionMap);
    }

    private Map<String, CodeNameDto> loadComCodeMap(String groupCode, String lang) {
        List<ComCodeResponse> comCodes = comCodeQueryUseCase.getCodesByGroupCode(groupCode, lang);
        Map<String, CodeNameDto> map = new HashMap<>();
        for (ComCodeResponse code : comCodes) {
            map.put(code.getCode(), CodeNameDto.of(code.getCode(), code.getName()));
        }
        return map;
    }

    private NodePathDto buildPathResponse(NodeContextDto context) {
        NodePathDto response = new NodePathDto();
        if (context.getBusinessId() != null) {
            response.setBusiness(NodePathItemDto.of(context.getBusinessId(), context.getBusinessName()));
        }
        if (context.getFolderId() != null) {
            response.setFolder(NodePathItemDto.of(context.getFolderId(), context.getFolderName()));
        }
        if (context.getModuleId() != null) {
            response.setModule(NodePathItemDto.of(context.getModuleId(), context.getModuleName()));
        }
        if (context.getWorkstreamId() != null) {
            response.setWorkstream(NodePathItemDto.of(
                    context.getWorkstreamId(), context.getWorkstreamName()));
        }
        if (context.getProjectId() != null) {
            response.setProject(NodePathItemDto.of(context.getProjectId(), context.getProjectName()));
        }
        if (context.getInitiativeId() != null) {
            response.setInitiative(NodePathItemDto.of(
                    context.getInitiativeId(), context.getInitiativeName()));
        }
        if (context.getMeasureId() != null) {
            response.setMeasure(NodePathItemDto.of(context.getMeasureId(), context.getMeasureName()));
        }
        return response;
    }

    private String resolveNodeName(NodeType nodeType, NodeContextDto context) {
        return switch (nodeType) {
            case MODULE -> context.getModuleName();
            case WORKSTREAM -> context.getWorkstreamName();
            case PROJECT -> context.getProjectName();
            case INITIATIVE -> context.getInitiativeName();
            case MEASURE -> context.getMeasureName();
            default -> null;
        };
    }

    private NodeStaffingDto buildStaffingResponse(NodeContextDto context,
            Map<Long, UserStaffingDto> staffingUserById, CodeMaps codeMaps) {
        NodeStaffingDto staffing = new NodeStaffingDto();
        staffing.setPmo(toStaffingUserResponse(staffingUserById.get(context.getPmoId()), codeMaps));
        staffing.setModuleLeader(toStaffingUserResponse(
                staffingUserById.get(context.getModuleLeaderId()), codeMaps));
        staffing.setModuleController(toStaffingUserResponse(
                staffingUserById.get(context.getModuleControllerId()), codeMaps));
        staffing.setBoardCoach(toStaffingUserResponse(staffingUserById.get(context.getBoardCoachId()), codeMaps));
        staffing.setMeasureOwner(toStaffingUserResponse(staffingUserById.get(context.getMeasureOwnerId()), codeMaps));
        return staffing;
    }

    private StaffingUserDto toStaffingUserResponse(UserStaffingDto dto, CodeMaps codeMaps) {
        if (dto == null) {
            return null;
        }
        CodeNameDto department = dto.getDepartmentCode() != null
                ? codeMaps.departmentMap.get(dto.getDepartmentCode())
                : null;
        CodeNameDto position = dto.getPositionCode() != null
                ? codeMaps.positionMap.get(dto.getPositionCode())
                : null;
        CodeNameDto role = dto.getRoleCode() != null
                ? CodeNameDto.of(dto.getRoleCode(), dto.getRoleName())
                : null;
        return StaffingUserDto.of(dto.getUserId(), dto.getUserName(), dto.getEmail(),
                department, position, role);
    }

    private List<StaffingUserDto> filterCandidatesByMinRank(List<UserStaffingDto> candidates,
            Map<Long, StaffingUserDto> candidateById, int minRank) {
        return candidates.stream()
                .filter(dto -> roleRank(dto.getRoleCode()) >= minRank)
                .map(dto -> candidateById.get(dto.getUserId()))
                .filter(Objects::nonNull)
                .toList();
    }

    private int roleRank(String roleCode) {
        Role role = Role.fromCode(roleCode);
        return role != null ? role.getLevel() : 0;
    }

    private static class CodeMaps {
        private final Map<String, CodeNameDto> departmentMap;
        private final Map<String, CodeNameDto> positionMap;

        private CodeMaps(Map<String, CodeNameDto> departmentMap,
                Map<String, CodeNameDto> positionMap) {
            this.departmentMap = departmentMap;
            this.positionMap = positionMap;
        }
    }

}
