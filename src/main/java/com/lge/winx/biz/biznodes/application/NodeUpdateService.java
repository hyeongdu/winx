package com.lge.winx.biz.biznodes.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.biznodes.application.dto.NodeModuleUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateCommand;
import com.lge.winx.biz.biznodes.application.dto.NodeUpdateResult;
import com.lge.winx.biz.biznodes.application.port.NodeUpdateUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.ModuleMeasureType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeNameDuplicateCheckPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeUpdatePort;
import com.lge.winx.biz.biznodes.persistence.repository.ModuleMeasureTypeRepository;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureNameUpdateUseCase;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class NodeUpdateService implements NodeUpdateUseCase {

    private final NodeUpdatePort nodeUpdatePort;
    private final NodeNameDuplicateCheckPort nodeNameDuplicateCheckPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final MeasureNameUpdateUseCase measureNameUpdateUseCase;
    private final ModuleMeasureTypeRepository moduleMeasureTypeRepository;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#command.businessId, 'NODE_TREE_RENAME_NODE')")
    public NodeUpdateResult update(NodeUpdateCommand command) {
        if (command.getName() == null || command.getName().isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        Long userId = resolveUserId();
        resolveUser(userId);

        String updId = String.valueOf(userId);
        LocalDateTime updDtm = AppClock.nowDateTime();

        switch (command.getType()) {
            case MODULE -> updateModule(command, updId, updDtm);
            case WORKSTREAM -> updateWorkstream(command, updId, updDtm);
            case PROJECT -> updateProject(command, updId, updDtm);
            case INITIATIVE -> updateInitiative(command, updId, updDtm);
            case MEASURE -> updateMeasure(command);
            default -> throw new CustomApiException(BaseErrorCode.NODE_UPDATE_UNSUPPORTED_TYPE);
        }

        return new NodeUpdateResult(command.getId(), command.getType(), command.getName());
    }

    /**
     * 모듈 이름 변경 + (선택) module_measure_type 전체 동기화.
     * {@link NodeModuleUpdateService}에서만 호출합니다.
     */
    NodeUpdateResult updateModuleWithMeasureTypes(NodeModuleUpdateCommand command) {
        if (command.getName() == null || command.getName().isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        String normalizedName = command.getName().trim();
        Long userId = resolveUserId();
        resolveUser(userId);
        String updId = String.valueOf(userId);
        LocalDateTime updDtm = AppClock.nowDateTime();

        NodeModule module = nodeUpdatePort.findModuleById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(module.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        String currentName = module.getName() == null ? "" : module.getName().trim();
        boolean nameChanged = !normalizedName.equals(currentName);

        Set<String> existingTypeCodes = moduleMeasureTypeRepository.findByNodeModuleId(command.getId()).stream()
                .map(ModuleMeasureType::getMeasureTypeCode)
                .collect(Collectors.toCollection(HashSet::new));

        boolean syncTypes = command.getMeasureTypeCodes() != null;
        Set<String> desiredTypeCodes =
                syncTypes ? normalizedMeasureTypeCodeSet(command.getMeasureTypeCodes()) : null;
        boolean typesChanged = syncTypes && !existingTypeCodes.equals(desiredTypeCodes);

        if (!nameChanged && !typesChanged) {
            return new NodeUpdateResult(module.getId(), NodeType.MODULE, module.getName());
        }

        if (nameChanged) {
            Long folderId = module.getNodeFolderId();
            if (folderId != null) {
                if (nodeNameDuplicateCheckPort.existsModuleNameByFolderId(folderId, normalizedName, module.getId())) {
                    throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
                }
            } else if (nodeNameDuplicateCheckPort.existsModuleNameByBusinessId(
                    businessId, normalizedName, module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
            module.rename(normalizedName, updId, updDtm);
        }

        if (syncTypes && typesChanged) {
            syncModuleMeasureTypes(command.getId(), existingTypeCodes, desiredTypeCodes, updId, updDtm);
        }

        return new NodeUpdateResult(module.getId(), NodeType.MODULE, module.getName());
    }

    private static Set<String> normalizedMeasureTypeCodeSet(List<String> raw) {
        return raw.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(HashSet::new));
    }

    private void syncModuleMeasureTypes(Long moduleId, Set<String> existing, Set<String> desired, String regId,
            LocalDateTime regDtm) {
        Set<String> toRemove = new HashSet<>(existing);
        toRemove.removeAll(desired);
        Set<String> toAdd = new HashSet<>(desired);
        toAdd.removeAll(existing);
        if (!toRemove.isEmpty()) {
            moduleMeasureTypeRepository.deleteByNodeModuleIdAndMeasureTypeCodeIn(moduleId, toRemove);
        }
        for (String code : toAdd) {
            moduleMeasureTypeRepository.save(ModuleMeasureType.create(moduleId, code, regId, regDtm));
        }
    }

    private void updateModule(NodeUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeModule module = nodeUpdatePort.findModuleById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(module.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        Long folderId = module.getNodeFolderId();
        if (folderId != null) {
            if (nodeNameDuplicateCheckPort.existsModuleNameByFolderId(folderId, command.getName(), module.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else if (nodeNameDuplicateCheckPort.existsModuleNameByBusinessId(businessId, command.getName(), module.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        module.rename(command.getName(), updId, updDtm);
    }

    private void updateWorkstream(NodeUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeWorkstream workstream = nodeUpdatePort.findWorkstreamById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(workstream.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        if (nodeNameDuplicateCheckPort.existsWorkstreamNameByModuleId(
                workstream.getNodeModuleId(), command.getName(), workstream.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        workstream.rename(command.getName(), updId, updDtm);
    }

    private void updateProject(NodeUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeProject project = nodeUpdatePort.findProjectById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(project.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        if (nodeNameDuplicateCheckPort.existsProjectNameByWorkstreamId(
                project.getNodeWorkstreamId(), command.getName(), project.getId())) {
            throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
        }
        project.rename(command.getName(), updId, updDtm);
    }

    private void updateInitiative(NodeUpdateCommand command, String updId, LocalDateTime updDtm) {
        NodeInitiative initiative = nodeUpdatePort.findInitiativeById(command.getId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_UPDATE_NOT_FOUND));
        Long businessId = requireBusinessId(initiative.getNodeBusinessId());
        validateBusinessMatch(command.getBusinessId(), businessId);

        if (initiative.getNodeProjectId() != null) {
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByProjectId(
                    initiative.getNodeProjectId(), command.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else if (initiative.getNodeWorkstreamId() != null) {
            if (nodeNameDuplicateCheckPort.existsInitiativeNameByWorkstreamId(
                    initiative.getNodeWorkstreamId(), command.getName(), initiative.getId())) {
                throw new CustomApiException(BaseErrorCode.NODE_DUPLICATE_NAME);
            }
        } else {
            throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND);
        }
        initiative.rename(command.getName(), updId, updDtm);
    }

    private void updateMeasure(NodeUpdateCommand command) {
        measureNameUpdateUseCase.updateName(command.getBusinessId(), command.getId(), command.getName());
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
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_BUSINESS_MISMATCH);
        }
    }

    private Long requireBusinessId(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_BUSINESS_NOT_FOUND);
        }
        return businessId;
    }
}
