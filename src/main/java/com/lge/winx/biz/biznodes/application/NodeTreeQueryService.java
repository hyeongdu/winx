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
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeTreeQueryService implements NodeTreeQueryUseCase {

    private final NodeTreeQueryPort nodeTreeQueryPort;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'NODE_TREE_NODE_VIEW')")
    public NodeTreeResponse getTree(Long businessId, Integer year) {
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
        List<NodeModule> modules = nodeTreeQueryPort.findModulesByBusinessId(businessId).stream()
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
                .sorted(Comparator.comparing(NodeWorkstream::getName,
                        Comparator.nullsLast(String::compareToIgnoreCase)))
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
        List<NodeInitiative> initiatives = nodeTreeQueryPort.findInitiativesByBusinessId(businessId).stream()
                .sorted(Comparator.comparing(NodeInitiative::getName,
                        Comparator.nullsLast(String::compareToIgnoreCase)))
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
        List<NodeMeasure> measures = nodeTreeQueryPort.findMeasuresByBusinessIdAndYear(businessId, year).stream()
                .sorted(Comparator.comparing(NodeMeasure::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .toList();
        for (NodeMeasure measure : measures) {
            NodeTreeNodeDto measureNode = NodeTreeNodeDto.ofMeasure(
                    measure.getId(),
                    NodeType.MEASURE.value(),
                    measure.getName(),
                    resolveMeasureLevel(measure.getMeasureLevelCode()),
                    measure.getTrackingId(),
                    Boolean.TRUE.equals(measure.getIsSecure()));
            NodeTreeNodeDto initiativeNode = initiativeNodeById.get(measure.getNodeInitiativeId());
            if (initiativeNode == null) {
                throw new CustomApiException(BaseErrorCode.NODE_PARENT_NOT_FOUND,
                        "Measure has no initiative: " + measure.getId());
            }
            initiativeNode.getChildren().add(measureNode);
        }

        populateMeasureCount(root);
        subtractTmpModuleSubtreeMeasureCountsFromRoot(root, modules, moduleNodeById);

        NodeTreeResponse dto = new NodeTreeResponse();
        dto.setRoot(root);
        return dto;
    }

    private int populateMeasureCount(NodeTreeNodeDto node) {
        if (node.getChildren() == null || node.getChildren().isEmpty()) {
            // leaf 노드인데 measureCount가 없으면 0으로 세팅 (measure 타입은 ofMeasure에서 이미 1로 세팅됨)
            int count = node.getMeasureCount() == null ? 0 : node.getMeasureCount();
            node.setMeasureCount(count);
            return count;
        }

        int measureCount = node.getChildren().stream()
                .mapToInt(this::populateMeasureCount)
                .sum();
        node.setMeasureCount(measureCount);
        return measureCount;
    }

    private void subtractTmpModuleSubtreeMeasureCountsFromRoot(
            NodeTreeNodeDto root,
            List<NodeModule> modules,
            Map<Long, NodeTreeNodeDto> moduleNodeById) {
        int tmpSubtreeMeasures = modules.stream()
                .filter(m -> Boolean.TRUE.equals(m.getIsTmp()))
                .mapToInt(m -> {
                    NodeTreeNodeDto moduleNode = moduleNodeById.get(m.getId());
                    if (moduleNode == null || moduleNode.getMeasureCount() == null) {
                        return 0;
                    }
                    return moduleNode.getMeasureCount();
                })
                .sum();
        int rootCount = root.getMeasureCount() == null ? 0 : root.getMeasureCount();
        root.setMeasureCount(Math.max(0, rootCount - tmpSubtreeMeasures));
    }

    private Integer resolveMeasureLevel(String measureLevelCode) {
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            return null;
        }

        try {
            MeasureLevelCode levelCode = MeasureLevelCode.fromCode(measureLevelCode);
            return extractLevelNumber(levelCode.name());
        } catch (IllegalArgumentException ignore) {
            // If the stored value is not a com_code value (e.g. \"IL1\"), parse it directly.
            return extractLevelNumber(measureLevelCode);
        }
    }

    private Integer extractLevelNumber(String value) {
        String digits = value.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return null;
        }
        return Integer.parseInt(digits);
    }
}
