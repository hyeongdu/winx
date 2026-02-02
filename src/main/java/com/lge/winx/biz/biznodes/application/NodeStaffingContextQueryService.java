package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.api.dto.CodeNameResponse;
import com.lge.winx.biz.biznodes.api.dto.NodePathItemResponse;
import com.lge.winx.biz.biznodes.api.dto.NodePathResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingCandidatesResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingContextResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeStaffingResponse;
import com.lge.winx.biz.biznodes.api.dto.StaffingUserResponse;
import com.lge.winx.biz.biznodes.application.dto.UserStaffingDto;
import com.lge.winx.biz.biznodes.application.port.NodeStaffingContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingNodeQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeStaffingUserQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.persistence.entity.ComCode;
import com.lge.winx.common.persistence.port.ComCodeQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeStaffingContextQueryService implements NodeStaffingContextQueryUseCase {

    private static final String TYPE_MODULE = "module";
    private static final String TYPE_WORKSTREAM = "workstream";
    private static final String TYPE_PROJECT = "project";
    private static final String TYPE_INITIATIVE = "initiative";
    private static final String TYPE_MEASURE = "measure";
    private static final String GROUP_DEPARTMENT = "department_code";
    private static final String GROUP_POSITION = "position_code";

    private final NodeStaffingNodeQueryPort nodeStaffingNodeQueryPort;
    private final NodeStaffingUserQueryPort nodeStaffingUserQueryPort;
    private final ComCodeQueryPort comCodeQueryPort;

    @Override
    public NodeStaffingContextResponse getContext(String nodeType, Long nodeId, String lang) {
        String type = normalizeType(nodeType);
        if (type == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "nodeType is required.");
        }
        if (nodeId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "nodeId is required.");
        }

        NodeContext context = loadNodeContext(type, nodeId);
        Long businessId = context.business != null ? context.business.getId() : null;
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                    "Business not found for node: " + nodeId);
        }

        List<Long> staffingUserIds = context.getStaffingUserIds();
        Map<Long, UserStaffingDto> staffingUserById = toUserMap(
                nodeStaffingUserQueryPort.findUsersByBusinessIdAndUserIds(businessId, staffingUserIds));

        List<UserStaffingDto> candidates = nodeStaffingUserQueryPort.findCandidatesByBusinessId(businessId);

        CodeMaps codeMaps = resolveCodeMaps(staffingUserById.values(), candidates, lang);

        NodeStaffingResponse staffing = buildStaffingResponse(context, staffingUserById, codeMaps);
        List<StaffingUserResponse> candidateResponses = candidates.stream()
                .map(dto -> toStaffingUserResponse(dto, codeMaps))
                .toList();
        NodeStaffingCandidatesResponse candidateWrapper = new NodeStaffingCandidatesResponse();
        candidateWrapper.setPmo(candidateResponses);
        candidateWrapper.setModuleLeader(candidateResponses);
        candidateWrapper.setModuleController(candidateResponses);
        candidateWrapper.setBoardCoach(candidateResponses);
        candidateWrapper.setMeasureOwner(candidateResponses);

        return new NodeStaffingContextResponse(
                context.nodeType,
                context.nodeId,
                context.nodeName,
                buildPathResponse(context),
                staffing,
                candidateWrapper);
    }

    private String normalizeType(String nodeType) {
        if (nodeType == null || nodeType.isBlank()) {
            return null;
        }
        return nodeType.toLowerCase(Locale.ROOT);
    }

    private NodeContext loadNodeContext(String nodeType, Long nodeId) {
        return switch (nodeType) {
            case TYPE_MODULE -> loadModuleContext(nodeId);
            case TYPE_WORKSTREAM -> loadWorkstreamContext(nodeId);
            case TYPE_PROJECT -> loadProjectContext(nodeId);
            case TYPE_INITIATIVE -> loadInitiativeContext(nodeId);
            case TYPE_MEASURE -> loadMeasureContext(nodeId);
            default -> throw new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                    "Unsupported nodeType: " + nodeType);
        };
    }

    private NodeContext loadModuleContext(Long moduleId) {
        NodeModule module = nodeStaffingNodeQueryPort.findModuleById(moduleId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "Module not found: " + moduleId));
        NodeFolder folder = null;
        if (module.getNodeFolderId() != null) {
            folder = nodeStaffingNodeQueryPort.findFolderById(module.getNodeFolderId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Folder not found: " + module.getNodeFolderId()));
        }
        Long businessId = module.getNodeBusinessId() != null
                ? module.getNodeBusinessId()
                : (folder != null ? folder.getNodeBusinessId() : null);
        NodeBusiness business = businessId != null
                ? nodeStaffingNodeQueryPort.findBusinessById(businessId).orElse(null)
                : null;
        return NodeContext.builder(TYPE_MODULE, module.getId(), module.getName())
                .business(business)
                .folder(folder)
                .module(module)
                .staffing(module.getPmoId(), module.getModuleLeaderId(),
                        module.getModuleControllerId(), module.getBoardCoachId(), null)
                .build();
    }

    private NodeContext loadWorkstreamContext(Long workstreamId) {
        NodeWorkstream workstream = nodeStaffingNodeQueryPort.findWorkstreamById(workstreamId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "Workstream not found: " + workstreamId));
        NodeModule module = nodeStaffingNodeQueryPort.findModuleById(workstream.getNodeModuleId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Module not found: " + workstream.getNodeModuleId()));
        NodeFolder folder = null;
        if (module.getNodeFolderId() != null) {
            folder = nodeStaffingNodeQueryPort.findFolderById(module.getNodeFolderId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Folder not found: " + module.getNodeFolderId()));
        }
        Long businessId = module.getNodeBusinessId() != null
                ? module.getNodeBusinessId()
                : (folder != null ? folder.getNodeBusinessId() : null);
        NodeBusiness business = businessId != null
                ? nodeStaffingNodeQueryPort.findBusinessById(businessId).orElse(null)
                : null;
        return NodeContext.builder(TYPE_WORKSTREAM, workstream.getId(), workstream.getName())
                .business(business)
                .folder(folder)
                .module(module)
                .workstream(workstream)
                .staffing(workstream.getPmoId(), workstream.getModuleLeaderId(),
                        workstream.getModuleControllerId(), workstream.getBoardCoachId(), null)
                .build();
    }

    private NodeContext loadProjectContext(Long projectId) {
        NodeProject project = nodeStaffingNodeQueryPort.findProjectById(projectId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "Project not found: " + projectId));
        NodeWorkstream workstream = nodeStaffingNodeQueryPort.findWorkstreamById(project.getNodeWorkstreamId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Workstream not found: " + project.getNodeWorkstreamId()));
        NodeModule module = nodeStaffingNodeQueryPort.findModuleById(workstream.getNodeModuleId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Module not found: " + workstream.getNodeModuleId()));
        NodeFolder folder = null;
        if (module.getNodeFolderId() != null) {
            folder = nodeStaffingNodeQueryPort.findFolderById(module.getNodeFolderId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Folder not found: " + module.getNodeFolderId()));
        }
        Long businessId = module.getNodeBusinessId() != null
                ? module.getNodeBusinessId()
                : (folder != null ? folder.getNodeBusinessId() : null);
        NodeBusiness business = businessId != null
                ? nodeStaffingNodeQueryPort.findBusinessById(businessId).orElse(null)
                : null;
        return NodeContext.builder(TYPE_PROJECT, project.getId(), project.getName())
                .business(business)
                .folder(folder)
                .module(module)
                .workstream(workstream)
                .project(project)
                .staffing(project.getPmoId(), project.getModuleLeaderId(),
                        project.getModuleControllerId(), project.getBoardCoachId(), null)
                .build();
    }

    private NodeContext loadInitiativeContext(Long initiativeId) {
        NodeInitiative initiative = nodeStaffingNodeQueryPort.findInitiativeById(initiativeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "Initiative not found: " + initiativeId));
        NodeProject project = null;
        NodeWorkstream workstream;
        if (initiative.getNodeProjectId() != null) {
            project = nodeStaffingNodeQueryPort.findProjectById(initiative.getNodeProjectId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Project not found: " + initiative.getNodeProjectId()));
            workstream = nodeStaffingNodeQueryPort.findWorkstreamById(project.getNodeWorkstreamId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Workstream not found: " + project.getNodeWorkstreamId()));
        } else if (initiative.getNodeWorkstreamId() != null) {
            workstream = nodeStaffingNodeQueryPort.findWorkstreamById(initiative.getNodeWorkstreamId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Workstream not found: " + initiative.getNodeWorkstreamId()));
        } else {
            throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                    "Initiative has no workstream or project: " + initiativeId);
        }
        NodeModule module = nodeStaffingNodeQueryPort.findModuleById(workstream.getNodeModuleId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Module not found: " + workstream.getNodeModuleId()));
        NodeFolder folder = null;
        if (module.getNodeFolderId() != null) {
            folder = nodeStaffingNodeQueryPort.findFolderById(module.getNodeFolderId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Folder not found: " + module.getNodeFolderId()));
        }
        Long businessId = module.getNodeBusinessId() != null
                ? module.getNodeBusinessId()
                : (folder != null ? folder.getNodeBusinessId() : null);
        NodeBusiness business = businessId != null
                ? nodeStaffingNodeQueryPort.findBusinessById(businessId).orElse(null)
                : null;
        return NodeContext.builder(TYPE_INITIATIVE, initiative.getId(), initiative.getName())
                .business(business)
                .folder(folder)
                .module(module)
                .workstream(workstream)
                .project(project)
                .initiative(initiative)
                .staffing(initiative.getPmoId(), initiative.getModuleLeaderId(),
                        initiative.getModuleControllerId(), initiative.getBoardCoachId(), null)
                .build();
    }

    private NodeContext loadMeasureContext(Long measureId) {
        NodeMeasure measure = nodeStaffingNodeQueryPort.findMeasureById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "Measure not found: " + measureId));
        NodeInitiative initiative = nodeStaffingNodeQueryPort.findInitiativeById(measure.getNodeInitiativeId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Initiative not found: " + measure.getNodeInitiativeId()));

        NodeProject project = null;
        NodeWorkstream workstream;
        if (initiative.getNodeProjectId() != null) {
            project = nodeStaffingNodeQueryPort.findProjectById(initiative.getNodeProjectId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Project not found: " + initiative.getNodeProjectId()));
            workstream = nodeStaffingNodeQueryPort.findWorkstreamById(project.getNodeWorkstreamId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Workstream not found: " + project.getNodeWorkstreamId()));
        } else if (initiative.getNodeWorkstreamId() != null) {
            workstream = nodeStaffingNodeQueryPort.findWorkstreamById(initiative.getNodeWorkstreamId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Workstream not found: " + initiative.getNodeWorkstreamId()));
        } else {
            throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                    "Initiative has no workstream or project: " + initiative.getId());
        }
        NodeModule module = nodeStaffingNodeQueryPort.findModuleById(workstream.getNodeModuleId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Module not found: " + workstream.getNodeModuleId()));
        NodeFolder folder = null;
        if (module.getNodeFolderId() != null) {
            folder = nodeStaffingNodeQueryPort.findFolderById(module.getNodeFolderId())
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Folder not found: " + module.getNodeFolderId()));
        }
        Long businessId = module.getNodeBusinessId() != null
                ? module.getNodeBusinessId()
                : (folder != null ? folder.getNodeBusinessId() : null);
        NodeBusiness business = businessId != null
                ? nodeStaffingNodeQueryPort.findBusinessById(businessId).orElse(null)
                : null;
        return NodeContext.builder(TYPE_MEASURE, measure.getId(), measure.getName())
                .business(business)
                .folder(folder)
                .module(module)
                .workstream(workstream)
                .project(project)
                .initiative(initiative)
                .measure(measure)
                .staffing(measure.getPmoId(), measure.getModuleLeaderId(),
                        measure.getModuleControllerId(), measure.getBoardCoachId(), measure.getMeasureOwnerId())
                .build();
    }

    private Map<Long, UserStaffingDto> toUserMap(List<UserStaffingDto> users) {
        Map<Long, UserStaffingDto> map = new HashMap<>();
        for (UserStaffingDto user : users) {
            map.put(user.getUserId(), user);
        }
        return map;
    }

    private CodeMaps resolveCodeMaps(Iterable<UserStaffingDto> staffingUsers, List<UserStaffingDto> candidates,
            String lang) {
        Set<String> departmentCodes = new HashSet<>();
        Set<String> positionCodes = new HashSet<>();
        for (UserStaffingDto dto : staffingUsers) {
            if (dto.getDepartmentCode() != null) {
                departmentCodes.add(dto.getDepartmentCode());
            }
            if (dto.getPositionCode() != null) {
                positionCodes.add(dto.getPositionCode());
            }
        }
        for (UserStaffingDto dto : candidates) {
            if (dto.getDepartmentCode() != null) {
                departmentCodes.add(dto.getDepartmentCode());
            }
            if (dto.getPositionCode() != null) {
                positionCodes.add(dto.getPositionCode());
            }
        }
        Map<String, CodeNameResponse> departmentMap = loadComCodeMap(GROUP_DEPARTMENT, departmentCodes, lang);
        Map<String, CodeNameResponse> positionMap = loadComCodeMap(GROUP_POSITION, positionCodes, lang);
        return new CodeMaps(departmentMap, positionMap);
    }

    private Map<String, CodeNameResponse> loadComCodeMap(String groupCode, Set<String> codes, String lang) {
        if (codes == null || codes.isEmpty()) {
            return Map.of();
        }
        List<ComCode> comCodes = comCodeQueryPort.findActiveCodesByGroupCodeAndCodeIn(groupCode,
                new ArrayList<>(codes));
        Map<String, CodeNameResponse> map = new HashMap<>();
        for (ComCode code : comCodes) {
            String name = resolveName(code.getName(), code.getNameEn(), lang);
            map.put(code.getCode(), new CodeNameResponse(code.getCode(), name));
        }
        return map;
    }

    private String resolveName(String name, String nameEn, String lang) {
        if (lang != null && lang.toLowerCase(Locale.ROOT).startsWith("en")
                && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name != null ? name : "";
    }

    private NodePathResponse buildPathResponse(NodeContext context) {
        NodePathResponse response = new NodePathResponse();
        if (context.business != null) {
            response.setBusiness(new NodePathItemResponse(context.business.getId(), context.business.getName()));
        }
        if (context.folder != null) {
            response.setFolder(new NodePathItemResponse(context.folder.getId(), context.folder.getName()));
        }
        if (context.module != null) {
            response.setModule(new NodePathItemResponse(context.module.getId(), context.module.getName()));
        }
        if (context.workstream != null) {
            response.setWorkstream(new NodePathItemResponse(context.workstream.getId(), context.workstream.getName()));
        }
        if (context.project != null) {
            response.setProject(new NodePathItemResponse(context.project.getId(), context.project.getName()));
        }
        if (context.initiative != null) {
            response.setInitiative(new NodePathItemResponse(context.initiative.getId(), context.initiative.getName()));
        }
        if (context.measure != null) {
            response.setMeasure(new NodePathItemResponse(context.measure.getId(), context.measure.getName()));
        }
        return response;
    }

    private NodeStaffingResponse buildStaffingResponse(NodeContext context,
            Map<Long, UserStaffingDto> staffingUserById, CodeMaps codeMaps) {
        NodeStaffingResponse staffing = new NodeStaffingResponse();
        staffing.setPmo(toStaffingUserResponse(staffingUserById.get(context.pmoId), codeMaps));
        staffing.setModuleLeader(toStaffingUserResponse(staffingUserById.get(context.moduleLeaderId), codeMaps));
        staffing.setModuleController(toStaffingUserResponse(
                staffingUserById.get(context.moduleControllerId), codeMaps));
        staffing.setBoardCoach(toStaffingUserResponse(staffingUserById.get(context.boardCoachId), codeMaps));
        staffing.setMeasureOwner(toStaffingUserResponse(staffingUserById.get(context.measureOwnerId), codeMaps));
        return staffing;
    }

    private StaffingUserResponse toStaffingUserResponse(UserStaffingDto dto, CodeMaps codeMaps) {
        if (dto == null) {
            return null;
        }
        CodeNameResponse department = dto.getDepartmentCode() != null
                ? codeMaps.departmentMap.get(dto.getDepartmentCode())
                : null;
        CodeNameResponse position = dto.getPositionCode() != null
                ? codeMaps.positionMap.get(dto.getPositionCode())
                : null;
        CodeNameResponse role = dto.getRoleCode() != null
                ? new CodeNameResponse(dto.getRoleCode(), dto.getRoleName())
                : null;
        return new StaffingUserResponse(dto.getUserId(), dto.getUserName(), dto.getEmail(),
                department, position, role);
    }

    private static class CodeMaps {
        private final Map<String, CodeNameResponse> departmentMap;
        private final Map<String, CodeNameResponse> positionMap;

        private CodeMaps(Map<String, CodeNameResponse> departmentMap,
                Map<String, CodeNameResponse> positionMap) {
            this.departmentMap = departmentMap;
            this.positionMap = positionMap;
        }
    }

    private static class NodeContext {
        private final String nodeType;
        private final Long nodeId;
        private final String nodeName;
        private NodeBusiness business;
        private NodeFolder folder;
        private NodeModule module;
        private NodeWorkstream workstream;
        private NodeProject project;
        private NodeInitiative initiative;
        private NodeMeasure measure;
        private Long pmoId;
        private Long moduleLeaderId;
        private Long moduleControllerId;
        private Long boardCoachId;
        private Long measureOwnerId;

        private NodeContext(String nodeType, Long nodeId, String nodeName) {
            this.nodeType = nodeType;
            this.nodeId = nodeId;
            this.nodeName = nodeName;
        }

        private static NodeContext builder(String nodeType, Long nodeId, String nodeName) {
            return new NodeContext(nodeType, nodeId, nodeName);
        }

        private NodeContext business(NodeBusiness business) {
            this.business = business;
            return this;
        }

        private NodeContext folder(NodeFolder folder) {
            this.folder = folder;
            return this;
        }

        private NodeContext module(NodeModule module) {
            this.module = module;
            return this;
        }

        private NodeContext workstream(NodeWorkstream workstream) {
            this.workstream = workstream;
            return this;
        }

        private NodeContext project(NodeProject project) {
            this.project = project;
            return this;
        }

        private NodeContext initiative(NodeInitiative initiative) {
            this.initiative = initiative;
            return this;
        }

        private NodeContext measure(NodeMeasure measure) {
            this.measure = measure;
            return this;
        }

        private NodeContext staffing(Long pmoId, Long moduleLeaderId, Long moduleControllerId,
                Long boardCoachId, Long measureOwnerId) {
            this.pmoId = pmoId;
            this.moduleLeaderId = moduleLeaderId;
            this.moduleControllerId = moduleControllerId;
            this.boardCoachId = boardCoachId;
            this.measureOwnerId = measureOwnerId;
            return this;
        }

        private List<Long> getStaffingUserIds() {
            List<Long> ids = new ArrayList<>();
            addIfNotNull(ids, pmoId);
            addIfNotNull(ids, moduleLeaderId);
            addIfNotNull(ids, moduleControllerId);
            addIfNotNull(ids, boardCoachId);
            addIfNotNull(ids, measureOwnerId);
            return ids;
        }

        private void addIfNotNull(List<Long> ids, Long value) {
            if (value != null) {
                ids.add(value);
            }
        }
    }
}
