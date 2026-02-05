package com.lge.winx.biz.biznodes.application;

import com.lge.winx.biz.biznodes.api.dto.NodeTreeResponse;
import com.lge.winx.biz.biznodes.api.dto.NodeTreeNodeDto;
import com.lge.winx.biz.biznodes.application.port.NodeTreeQueryUseCase;
import com.lge.winx.biz.biznodes.domain.NodeType;
import com.lge.winx.biz.biznodes.persistence.entity.NodeBusiness;
import com.lge.winx.biz.biznodes.persistence.entity.NodeFolder;
import com.lge.winx.biz.biznodes.persistence.entity.NodeInitiative;
import com.lge.winx.biz.biznodes.persistence.entity.NodeModule;
import com.lge.winx.biz.biznodes.persistence.entity.NodeProject;
import com.lge.winx.biz.biznodes.persistence.entity.NodeWorkstream;
import com.lge.winx.biz.biznodes.persistence.port.NodeTreeQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeTreeQueryService implements NodeTreeQueryUseCase {

    private final NodeTreeQueryPort nodeTreeQueryPort;

    @Override
    public NodeTreeResponse getTree(Long businessId) {
        // business
        NodeBusiness business = nodeTreeQueryPort.findBusinessById(businessId)
                .orElseThrow(() -> new CustomApiException(
                        BaseErrorCode.NODE_BUSINESS_NOT_FOUND,
                        "Business not found: " + businessId));

        NodeTreeNodeDto root = NodeTreeNodeDto.of(
                business.getId(), NodeType.BUSINESS.value(), business.getName());

        // folders (business 하위에 하나만 존재)
        List<NodeFolder> folders = nodeTreeQueryPort.findFoldersByBusinessId(businessId).stream()
                .sorted(Comparator.comparing(NodeFolder::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        Map<Long, NodeTreeNodeDto> folderNodeById = new HashMap<>();
        for (NodeFolder folder : folders) {
            NodeTreeNodeDto folderNode = NodeTreeNodeDto.of(
                    folder.getId(), NodeType.FOLDER.value(), folder.getName());
            folderNodeById.put(folder.getId(), folderNode);
            root.getChildren().add(folderNode);
        }

        // modules (folder 하위 또는 business 하위)
        List<Long> folderIds = folders.stream().map(NodeFolder::getId).toList();
        Map<Long, NodeModule> moduleById = new HashMap<>();
        for (NodeModule module : nodeTreeQueryPort.findModulesByBusinessId(businessId)) {
            moduleById.put(module.getId(), module);
        }
        for (NodeModule module : nodeTreeQueryPort.findModulesByFolderIds(folderIds)) {
            moduleById.put(module.getId(), module);
        }
        List<NodeModule> modules = moduleById.values().stream()
                .sorted(Comparator
                        .comparing((NodeModule module) -> Boolean.TRUE.equals(module.getIsTmp()))
                        .thenComparing(NodeModule::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        Map<Long, NodeTreeNodeDto> moduleNodeById = new HashMap<>();
        for (NodeModule module : modules) {
            NodeTreeNodeDto moduleNode = NodeTreeNodeDto.of(
                    module.getId(), NodeType.MODULE.value(), module.getName());
            moduleNodeById.put(module.getId(), moduleNode);
            Long folderId = module.getNodeFolderId();
            if (folderId != null) {
                // folder 하위 module
                NodeTreeNodeDto folderNode = folderNodeById.get(folderId);
                if (folderNode == null) {
                    throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Module has no folder: " + module.getId());
                }
                folderNode.getChildren().add(moduleNode);
            } else {
                // business 하위 module
                root.getChildren().add(moduleNode);
            }
        }

        // workstreams (module 하위)
        List<Long> moduleIds = modules.stream().map(NodeModule::getId).toList();
        List<NodeWorkstream> workstreams = nodeTreeQueryPort.findWorkstreamsByModuleIds(moduleIds).stream()
                .sorted(Comparator.comparing(NodeWorkstream::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        Map<Long, NodeTreeNodeDto> workstreamNodeById = new HashMap<>();
        for (NodeWorkstream workstream : workstreams) {
            NodeTreeNodeDto workstreamNode = NodeTreeNodeDto.of(
                    workstream.getId(), NodeType.WORKSTREAM.value(), workstream.getName());
            workstreamNodeById.put(workstream.getId(), workstreamNode);
            Long moduleId = workstream.getNodeModuleId();
            NodeTreeNodeDto moduleNode = moduleNodeById.get(moduleId);
            if (moduleNode == null) {
                throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Workstream has no module: " + workstream.getId());
            }
            moduleNode.getChildren().add(workstreamNode);
        }

        // projects (workstream 하위, 존재할 수도/없을 수도 있음)
        List<Long> workstreamIds = workstreams.stream().map(NodeWorkstream::getId).toList();
        List<NodeProject> projects = nodeTreeQueryPort.findProjectsByWorkstreamIds(workstreamIds).stream()
                .sorted(Comparator.comparing(NodeProject::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        Map<Long, NodeTreeNodeDto> projectNodeById = new HashMap<>();
        for (NodeProject project : projects) {
            NodeTreeNodeDto projectNode = NodeTreeNodeDto.of(
                    project.getId(), NodeType.PROJECT.value(), project.getName());
            projectNodeById.put(project.getId(), projectNode);
            Long workstreamId = project.getNodeWorkstreamId();
            NodeTreeNodeDto workstreamNode = workstreamNodeById.get(workstreamId);
            if (workstreamNode == null) {
                throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Project has no workstream: " + project.getId());
            }
            workstreamNode.getChildren().add(projectNode);
        }

        // initiatives (project 하위 또는 workstream 하위)
        List<Long> projectIds = projects.stream().map(NodeProject::getId).toList();
        Map<Long, NodeInitiative> initiativeById = new HashMap<>();
        for (NodeInitiative initiative : nodeTreeQueryPort.findInitiativesByWorkstreamIds(workstreamIds)) {
            initiativeById.put(initiative.getId(), initiative);
        }
        for (NodeInitiative initiative : nodeTreeQueryPort.findInitiativesByProjectIds(projectIds)) {
            initiativeById.put(initiative.getId(), initiative);
        }
        List<NodeInitiative> initiatives = initiativeById.values().stream()
                .sorted(Comparator.comparing(NodeInitiative::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        Map<Long, NodeTreeNodeDto> initiativeNodeById = new HashMap<>();
        for (NodeInitiative initiative : initiatives) {
            NodeTreeNodeDto initiativeNode = NodeTreeNodeDto.of(
                    initiative.getId(), NodeType.INITIATIVE.value(), initiative.getName());
            initiativeNodeById.put(initiative.getId(), initiativeNode);
            Long projectId = initiative.getNodeProjectId();
            if (projectId != null) {
                // project 하위 initiative
                NodeTreeNodeDto projectNode = projectNodeById.get(projectId);
                if (projectNode == null) {
                    throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                            "Initiative has no project: " + initiative.getId());
                }
                projectNode.getChildren().add(initiativeNode);
                continue;
            }
            // workstream 하위 initiative
            NodeTreeNodeDto workstreamNode = workstreamNodeById.get(initiative.getNodeWorkstreamId());
            if (workstreamNode == null) {
                throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Initiative has no workstream: " + initiative.getId());
            }
            workstreamNode.getChildren().add(initiativeNode);
        }

        // measures (initiative 하위)
        List<Long> initiativeIds = initiatives.stream().map(NodeInitiative::getId).toList();
        List<NodeMeasure> measures = nodeTreeQueryPort.findMeasuresByInitiativeIds(initiativeIds).stream()
                .sorted(Comparator.comparing(NodeMeasure::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        for (NodeMeasure measure : measures) {
            NodeTreeNodeDto measureNode = NodeTreeNodeDto.of(
                    measure.getId(), NodeType.MEASURE.value(), measure.getName());
            NodeTreeNodeDto initiativeNode = initiativeNodeById.get(measure.getNodeInitiativeId());
            if (initiativeNode == null) {
                throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Measure has no initiative: " + measure.getId());
            }
            initiativeNode.getChildren().add(measureNode);
        }

        NodeTreeResponse dto = new NodeTreeResponse();
        dto.setRoot(root);
        sortChildrenByName(root);
        return dto;
    }

    private void sortChildrenByName(NodeTreeNodeDto node) {
        if (node.getChildren() == null || node.getChildren().isEmpty()) {
            return;
        }
        node.getChildren().sort(Comparator.comparing(
                NodeTreeNodeDto::getName, Comparator.nullsLast(String::compareToIgnoreCase)));
        for (NodeTreeNodeDto child : node.getChildren()) {
            sortChildrenByName(child);
        }
    }
}
