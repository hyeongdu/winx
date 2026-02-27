package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.biznodes.application.dto.CodeNameDto;
import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodePathDto;
import com.lge.winx.biz.biznodes.application.dto.NodePathItemDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingCandidatesDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingDto;
import com.lge.winx.biz.biznodes.application.dto.StaffingUserDto;
import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.port.NodeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

        NodeContextDto context = loadNodeContext(type, nodeId);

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

        List<Long> staffingUserIds = context.getStaffingUserIds();
        Map<Long, UserStaffingDto> staffingUserById = staffingUserIds.isEmpty()
                ? new HashMap<>()
                : toUserMap(nodeStaffingUserQueryPort.findUsersByBusinessIdAndUserIds(
                        businessId, staffingUserIds));

        List<UserStaffingDto> candidates = nodeStaffingUserQueryPort.findCandidatesByBusinessId(businessId);

        log.info("===> [StaffingContext] staffingIds={}, candidates={}",
                staffingUserIds.size(), candidates.size());

        CodeMaps codeMaps = loadCodeMaps(lang);

        NodeStaffingDto staffing = staffingUserIds.isEmpty()
                ? null
                : buildStaffingResponse(context, staffingUserById, codeMaps);

        List<StaffingUserDto> boardCoachCandidates = new ArrayList<>();
        List<StaffingUserDto> measureOwnerCandidates = new ArrayList<>();
        List<StaffingUserDto> measureControllerCandidates = new ArrayList<>();
        List<StaffingUserDto> moduleLeaderCandidates = new ArrayList<>();
        List<StaffingUserDto> pmoCandidates = new ArrayList<>();

        for (UserStaffingDto candidate : candidates) {
            StaffingUserDto dto = toStaffingUserResponse(candidate, codeMaps, true);
            if (dto == null) {
                continue;
            }
            int rank = roleRank(candidate.getRoleCode());
            if (rank >= MIN_BOARD_COACH) {
                boardCoachCandidates.add(dto);
            }
            if (rank >= MIN_MEASURE_OWNER) {
                measureOwnerCandidates.add(dto);
            }
            if (rank >= MIN_MEASURE_CONTROLLER) {
                measureControllerCandidates.add(dto);
            }
            if (rank >= MIN_MODULE_LEADER) {
                moduleLeaderCandidates.add(dto);
            }
            if (rank >= MIN_PMO) {
                pmoCandidates.add(dto);
            }
        }
        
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
            case BUSINESS -> nodeContextQueryPort.findBusinessContext(nodeId);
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
            case BUSINESS -> context.getBusinessName();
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
        staffing.setPmo(toAssignedStaffingUser(context.getPmoId(), staffingUserById, codeMaps, MIN_PMO));
        staffing.setModuleLeader(
                toAssignedStaffingUser(context.getModuleLeaderId(), staffingUserById, codeMaps, MIN_MODULE_LEADER));
        staffing.setModuleController(toAssignedStaffingUser(
                context.getModuleControllerId(), staffingUserById, codeMaps, MIN_MEASURE_CONTROLLER));
        staffing.setBoardCoach(
                toAssignedStaffingUser(context.getBoardCoachId(), staffingUserById, codeMaps, MIN_BOARD_COACH));
        staffing.setMeasureOwner(
                toAssignedStaffingUser(context.getMeasureOwnerId(), staffingUserById, codeMaps, MIN_MEASURE_OWNER));
        return staffing;
    }

    private StaffingUserDto toAssignedStaffingUser(Long userId, Map<Long, UserStaffingDto> staffingUserById,
            CodeMaps codeMaps, int minRoleLevel) {
        if (userId == null) {
            return null;
        }
        UserStaffingDto dto = staffingUserById.get(userId);
        if (dto == null) {
            return StaffingUserDto.of(userId, null, null, null, null, null, false);
        }
        return toStaffingUserResponse(dto, codeMaps, isEligibleForRole(dto, minRoleLevel));
    }

    private StaffingUserDto toStaffingUserResponse(UserStaffingDto dto, CodeMaps codeMaps, boolean eligible) {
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
                department, position, role, eligible);
    }

    private boolean isEligibleForRole(UserStaffingDto dto, int minRoleLevel) {
        if (dto == null) {
            return false;
        }
        Role role = Role.fromCode(dto.getRoleCode());
        return Boolean.TRUE.equals(dto.getUserActive())
                && Boolean.TRUE.equals(dto.getUserBusinessActive())
                && role != null
                && role.getLevel() >= minRoleLevel;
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
