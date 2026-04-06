package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.access.application.port.CandidateQueryUseCase;
import com.lge.winx.account.access.enums.CandidateType;
import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateModuleCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeCreateResult;
import com.lge.winx.biz.biznodes.application.port.NodeCreateUseCase;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.ModuleMeasureType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeNameDuplicateCheckPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeCreatePort;
import com.lge.winx.biz.biznodes.persistence.repository.ModuleMeasureTypeRepository;
import com.lge.winx.biz.measure.nodemeasure.api.dto.CreateNodeMeasureRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureCommandUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeCreateService implements NodeCreateUseCase {

    private record CreatePrep(Long businessId, String regId, LocalDateTime regDtm) {}

    private final NodeCreatePort nodeCreatePort;
    private final ModuleMeasureTypeRepository moduleMeasureTypeRepository;
    private final UserExistenceUseCase userExistenceUseCase;
    private final CandidateQueryUseCase candidateQueryUseCase;
    private final NodeMeasureCommandUseCase nodeMeasureCommandUseCase;
    private final InitiativeContextQueryUseCase initiativeContextQueryUseCase;
    private final NodeNameDuplicateCheckPort nodeNameDuplicateCheckPort;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_CREATE')")
    public NodeCreateResult create(NodeCreateCommand command) {
        CreatePrep prep = validateAndPrepareContext(command);
        Long id = createByType(command, prep.businessId(), prep.regId(), prep.regDtm());
        return new NodeCreateResult(id, command.getType(), command.getName());
    }

    /**
     * 모듈 생성 + (선택) Measure Type 매핑 저장.
     * <p>{@link NodeModuleCreateService}에서만 호출합니다.
     * 권한 검사는 해당 서비스의 {@code @PreAuthorize}에 둡니다.</p>
     */
    NodeCreateResult createModuleWithMeasureTypes(NodeCreateModuleCommand moduleCommand) {
        Long businessId = moduleCommand.getBusinessId();
        NodeCreateCommand command = NodeCreateCommand.builder()
                .type(NodeType.MODULE)
                .name(moduleCommand.getName())
                .parentType(NodeType.BUSINESS)
                .parentId(businessId)
                .businessId(businessId)
                .pmoId(moduleCommand.getPmoId())
                .moduleLeaderId(moduleCommand.getModuleLeaderId())
                .moduleControllerId(moduleCommand.getModuleControllerId())
                .boardCoachId(moduleCommand.getBoardCoachId())
                .measureOwnerId(null)
                .build();
        CreatePrep prep = validateAndPrepareContext(command);
        Long moduleId = createModule(command, prep.businessId(), prep.regId(), prep.regDtm());
        // measureTypeCodes가 있으면 module_measure_type에 신규 module id로 적재한다.
        persistModuleMeasureTypes(moduleId, moduleCommand.getMeasureTypeCodes(), prep.regId(), prep.regDtm());
        return new NodeCreateResult(moduleId, NodeType.MODULE, command.getName());
    }

    private CreatePrep validateAndPrepareContext(NodeCreateCommand command) {
        validateStaffing(command);
        Long userId = resolveUserId();
        resolveUser(userId);
        Long businessId = resolveBusinessIdForCreate(command);
        validateBusinessMatch(command.getBusinessId(), businessId);
        validateStaffingRoles(command, businessId);
        String regId = String.valueOf(userId);
        LocalDateTime regDtm = AppClock.nowDateTime();
        return new CreatePrep(businessId, regId, regDtm);
    }

    private void persistModuleMeasureTypes(Long moduleId, List<String> measureTypeCodes, String regId,
            LocalDateTime regDtm) {
        if (measureTypeCodes == null || measureTypeCodes.isEmpty()) {
            return;
        }
        List<String> distinctCodes = measureTypeCodes.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .distinct()
                .toList();
        for (String code : distinctCodes) {
            moduleMeasureTypeRepository.save(ModuleMeasureType.create(moduleId, code, regId, regDtm));
        }
    }

    private void validateStaffing(NodeCreateCommand command) {
        if (command.getPmoId() == null
                || command.getModuleLeaderId() == null
                || command.getModuleControllerId() == null
                || command.getBoardCoachId() == null) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_INVALID_STAFFING);
        }
        Set<Long> unique = new HashSet<>();
        unique.add(command.getPmoId());
        unique.add(command.getModuleLeaderId());
        unique.add(command.getModuleControllerId());
        unique.add(command.getBoardCoachId());
        if (unique.size() != 4) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_DUPLICATE_STAFFING);
        }
    }

    private void validateStaffingRoles(NodeCreateCommand command, Long businessId) {
        validateEligibleStaffingUser(command.getPmoId(), businessId, CandidateType.PMO);
        validateEligibleStaffingUser(command.getModuleLeaderId(), businessId, CandidateType.MODULE_LEADER);
        validateEligibleStaffingUser(command.getModuleControllerId(), businessId, CandidateType.MODULE_CONTROLLER);
        validateEligibleStaffingUser(command.getBoardCoachId(), businessId, CandidateType.BOARD_COACH);
        if (command.getType() == NodeType.MEASURE) {
            validateEligibleStaffingUser(command.getMeasureOwnerId(), businessId, CandidateType.MEASURE_OWNER);
        }
    }

    private void validateEligibleStaffingUser(Long assigneeUserId, Long businessId, CandidateType candidateType) {
        if (assigneeUserId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_INVALID_STAFFING);
        }
        if (!candidateQueryUseCase.isEligibleForStaffing(assigneeUserId, businessId, candidateType)) {
            throw new CustomApiException(BaseErrorCode.NODE_STAFFING_CANDIDATE_NOT_ELIGIBLE);
        }
    }

    private Long createByType(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {
        return switch (command.getType()) {
            case MODULE -> createModule(command, businessId, regId, regDtm);
            case WORKSTREAM -> createWorkstream(command, businessId, regId, regDtm);
            case PROJECT -> createProject(command, businessId, regId, regDtm);
            case INITIATIVE -> createInitiative(command, businessId, regId, regDtm);
            case MEASURE -> createMeasure(command);
            default -> throw new CustomApiException(BaseErrorCode.NODE_CREATE_UNSUPPORTED_TYPE);
        };
    }

    private Long createModule(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {
        Long nodeFolderId = command.getParentType() == NodeType.BUSINESS ? null : command.getParentId();

        if (nodeFolderId != null) {
            if (nodeNameDuplicateCheckPort.existsModuleNameByFolderId(nodeFolderId, command.getName(), -1L)) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else if (nodeNameDuplicateCheckPort.existsModuleNameByBusinessId(businessId, command.getName(), -1L)) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }

        NodeModule module = NodeModule.create(
                command.getName(),
                businessId,
                nodeFolderId,
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveModule(module);
    }

    private Long createWorkstream(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {
        if (nodeNameDuplicateCheckPort.existsWorkstreamNameByModuleId(command.getParentId(), command.getName(), -1L)) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }

        NodeWorkstream workstream = NodeWorkstream.create(
                command.getName(),
                businessId,
                command.getParentId(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveWorkstream(workstream);
    }

    private Long createProject(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {
        if (nodeNameDuplicateCheckPort.existsProjectNameByWorkstreamId(command.getParentId(), command.getName(), -1L)) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }

        NodeProject project = NodeProject.create(
                command.getName(),
                businessId,
                command.getParentId(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveProject(project);
    }

    private Long createInitiative(NodeCreateCommand command, Long businessId, String regId, LocalDateTime regDtm) {
        Long nodeWorkstreamId = command.getParentType() == NodeType.PROJECT ? null : command.getParentId();
        Long nodeProjectId = command.getParentType() == NodeType.PROJECT ? command.getParentId() : null;

        if (nodeProjectId != null) {
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByProjectId(nodeProjectId, command.getName(), -1L)) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else if (nodeNameDuplicateCheckPort.existsInitiativeNameByWorkstreamId(nodeWorkstreamId, command.getName(), -1L)) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }

        NodeInitiative initiative = NodeInitiative.create(
                command.getName(),
                businessId,
                nodeWorkstreamId,
                nodeProjectId,
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                regId,
                regDtm);
        return nodeCreatePort.saveInitiative(initiative);
    }

    private Long createMeasure(NodeCreateCommand command) {
        if (command.getMeasureOwnerId() == null) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_INVALID_STAFFING);
        }
        Long initiativeId = command.getParentId();
        var context = initiativeContextQueryUseCase.getContext(initiativeId);
        CreateNodeMeasureRequest request = new CreateNodeMeasureRequest();
        request.setName(command.getName());
        request.setBusinessId(command.getBusinessId());
        request.setModuleId(context.getModuleId());
        request.setWorkstreamId(context.getWorkstreamId());
        request.setProjectId(context.getProjectId());
        request.setInitiativeId(context.getInitiativeId());
        request.setMeasureOwnerId(command.getMeasureOwnerId());
        request.setPmoId(command.getPmoId());
        request.setModuleLeaderId(command.getModuleLeaderId());
        request.setModuleControllerId(command.getModuleControllerId());
        request.setBoardCoachId(command.getBoardCoachId());
        return nodeMeasureCommandUseCase.create(request);
    }

    private Long resolveBusinessIdForCreate(NodeCreateCommand command) {
        NodeType parentType = command.getParentType();
        Long parentId = command.getParentId();
        if (parentType == NodeType.BUSINESS) {
            return parentId;
        }
        if (parentType == NodeType.FOLDER) {
            return nodeCreatePort.findFolder(parentId)
                    .map(NodeFolder::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (parentType == NodeType.MODULE) {
            return nodeCreatePort.findModule(parentId)
                    .map(NodeModule::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (parentType == NodeType.WORKSTREAM) {
            return nodeCreatePort.findWorkstream(parentId)
                    .map(NodeWorkstream::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (parentType == NodeType.PROJECT) {
            return nodeCreatePort.findProject(parentId)
                    .map(NodeProject::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        if (parentType == NodeType.INITIATIVE) {
            return nodeCreatePort.findInitiative(parentId)
                    .map(NodeInitiative::getNodeBusinessId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND));
        }
        throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND);
    }

    private Long resolveUserId() {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();
        if (userId == null) {
            throw new CustomApiException(BaseErrorCode.UNAUTHORIZED);
        }
        return userId;
    }

    private User resolveUser(Long userId) {
        return userExistenceUseCase.findById(userId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_CREATE_USER_NOT_FOUND));
    }

    private void validateBusinessMatch(Long requestBusinessId, Long resolvedBusinessId) {
        if (requestBusinessId == null || !requestBusinessId.equals(resolvedBusinessId)) {
            throw new CustomApiException(BaseErrorCode.NODE_CREATE_BUSINESS_MISMATCH);
        }
    }
}
