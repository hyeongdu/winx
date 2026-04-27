package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.lge.winx.biz.biznodes.application.dto.CodeNameDto;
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
import com.lge.winx.account.access.application.dto.UserStaffingCandidateDto;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.access.persistence.port.UserAuthorityStaffingQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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

    private static final int MIN_MEASURE_OWNER = Role.MEASURE_OWNER.getLevel();
    private static final int MIN_MEASURE_CONTROLLER = Role.MODULE_CONTROLLER.getLevel();
    private static final int MIN_MODULE_LEADER = Role.MODULE_LEADER.getLevel();
    private static final int MIN_PMO = Role.PMO.getLevel();

    private final NodeContextQueryPort nodeContextQueryPort;
    private final NodeStaffingUserQueryPort nodeStaffingUserQueryPort;
    private final UserAuthorityStaffingQueryPort userAuthorityStaffingQueryPort;
    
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
                        businessId, staffingUserIds, lang));

        if (log.isDebugEnabled()) {
            log.debug("[StaffingContext] staffingUserIds={}, resolvedStaffingUserIds={}",
                    staffingUserIds, staffingUserById.keySet());
        }

        NodeStaffingDto staffing = staffingUserIds.isEmpty()
                ? null
                : buildStaffingResponse(context, staffingUserById);

        List<StaffingUserDto> boardCoachCandidates = userAuthorityStaffingQueryPort.findExactRoleCandidates(businessId, CandidateType.BOARD_COACH, lang)
                .stream()
                .map(this::toStaffingUserResponse)
                .toList();

        List<StaffingUserDto> measureOwnerCandidates = new ArrayList<>();
        List<StaffingUserDto> measureControllerCandidates = new ArrayList<>();
        List<StaffingUserDto> moduleLeaderCandidates = new ArrayList<>();
        List<StaffingUserDto> pmoCandidates = new ArrayList<>();

        List<UserStaffingCandidateDto> candidates = userAuthorityStaffingQueryPort.findEligibleCandidates(businessId, CandidateType.MEASURE_OWNER, lang);

        for (UserStaffingCandidateDto candidate : candidates) {
            StaffingUserDto dto = toStaffingUserResponse(candidate);
            if (dto == null) {
                continue;
            }

            int rank = roleRank(candidate.getRoleCode());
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
        candidateWrapper.setPmo(sortStaffingUsersByNameKo(pmoCandidates));
        candidateWrapper.setModuleLeader(sortStaffingUsersByNameKo(moduleLeaderCandidates));
        candidateWrapper.setModuleController(sortStaffingUsersByNameKo(measureControllerCandidates));
        candidateWrapper.setBoardCoach(sortStaffingUsersByNameKo(boardCoachCandidates));
        candidateWrapper.setMeasureOwner(sortStaffingUsersByNameKo(measureOwnerCandidates));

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
                candidateWrapper,
                context.getIsAuthInheritanceDetached());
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

    private NodeStaffingDto buildStaffingResponse(
        NodeContextDto context,
        Map<Long, UserStaffingDto> staffingUserById
    ) {
        NodeStaffingDto staffing = new NodeStaffingDto();
        staffing.setPmo(toAssignedStaffingUser(context.getPmoId(), staffingUserById, CandidateType.PMO));
        staffing.setModuleLeader(toAssignedStaffingUser(context.getModuleLeaderId(), staffingUserById, CandidateType.MODULE_LEADER));
        staffing.setModuleController(toAssignedStaffingUser(context.getModuleControllerId(), staffingUserById, CandidateType.MODULE_CONTROLLER));
        staffing.setBoardCoach(toAssignedStaffingUser(context.getBoardCoachId(), staffingUserById, CandidateType.BOARD_COACH));
        staffing.setMeasureOwner(toAssignedStaffingUser(context.getMeasureOwnerId(), staffingUserById, CandidateType.MEASURE_OWNER));
        return staffing;
    }

    private StaffingUserDto toAssignedStaffingUser(Long userId, Map<Long, UserStaffingDto> staffingUserById,
            CandidateType candidateType) {
        if (userId == null) {
            return null;
        }
        UserStaffingDto dto = staffingUserById.get(userId);
        if (dto == null) {
            return StaffingUserDto.of(userId, null, null, null, null, null, null, false);
        }
        return toStaffingUserResponse(dto, isEligibleForCandidateType(dto, candidateType));
    }

    private StaffingUserDto toStaffingUserResponse(UserStaffingDto dto, boolean eligible) {
        if (dto == null) {
            return null;
        }
        return StaffingUserDto.of(
                dto.getUserId(),
                dto.getUserName(),
                dto.getEmail(),
                CodeNameDto.of(dto.getDepartmentCode(), dto.getDepartmentName()),
                CodeNameDto.of(dto.getLegalEntityCode(), dto.getLegalEntityName()),
                CodeNameDto.of(dto.getPositionCode(), dto.getPositionName()),
                CodeNameDto.of(dto.getRoleCode(), dto.getRoleName()),
                eligible);
    }

    private StaffingUserDto toStaffingUserResponse(UserStaffingCandidateDto dto) {
        if (dto == null) {
            return null;
        }
        return StaffingUserDto.of(
                dto.getUserId(),
                dto.getUserName(),
                dto.getEmail(),
                CodeNameDto.of(dto.getDepartmentCode(), dto.getDepartmentName()),
                CodeNameDto.of(dto.getLegalEntityCode(), dto.getLegalEntityName()),
                CodeNameDto.of(dto.getPositionCode(), dto.getPositionName()),
                CodeNameDto.of(dto.getRoleCode(), dto.getRoleName()),
                true);
    }

    private boolean isEligibleForCandidateType(UserStaffingDto dto, CandidateType candidateType) {
        if (dto == null) {
            return false;
        }

        Role role = Role.fromCode(dto.getRoleCode());
        boolean userActive = Boolean.TRUE.equals(dto.getUserActive());
        boolean businessActive = Boolean.TRUE.equals(dto.getUserBusinessActive());

        // 현재 담당자 eligible 은 조회된 role 과 사업 소속 여부를 기준으로 계산한다.
        // - ADMIN 은 사업 소속이 없어도 허용
        // - BOARD_COACH: 해당 사업 소속 + exact match
        // - 그 외: 해당 사업 소속 + minimum level
        if (!userActive || role == null) {
            return false;
        }
        if (role == Role.ADMIN) {
            return true;
        }
        if (!businessActive) {
            return false;
        }
        if (candidateType.isExactMatch()) {
            return candidateType.getRoleCode().equals(dto.getRoleCode());
        }

        return role.getLevel() >= candidateType.getMinimumRoleLevel();
    }

    private int roleRank(String roleCode) {
        Role role = Role.fromCode(roleCode);
        return role != null ? role.getLevel() : 0;
    }

    private List<StaffingUserDto> sortStaffingUsersByNameKo(List<StaffingUserDto> users) {
        if (users == null || users.isEmpty()) {
            return users;
        }
        Collator collator = Collator.getInstance(Locale.KOREAN);
        return users.stream()
                .sorted(Comparator.comparing(StaffingUserDto::getName, Comparator.nullsLast(collator)))
                .toList();
    }
}
