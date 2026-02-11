package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeFolder.nodeFolder;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.biznodes.application.dto.NodePathContextDto;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodePathQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Optional<NodePathContextDto> findFolderPath(Long folderId) {
        NodePathContextDto dto = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName")))
                .from(nodeFolder)
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeFolder.nodeBusinessId))
                .where(nodeFolder.id.eq(folderId))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Map<Long, NodePathContextDto> findFolderPaths(List<Long> folderIds) {
        if (folderIds == null || folderIds.isEmpty()) {
            return Map.of();
        }
        List<NodePathContextDto> rows = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName")))
                .from(nodeFolder)
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeFolder.nodeBusinessId))
                .where(nodeFolder.id.in(folderIds))
                .fetch();
        Map<Long, NodePathContextDto> map = new HashMap<>();
        for (NodePathContextDto row : rows) {
            map.put(row.getFolderId(), row);
        }
        return map;
    }

    public Optional<NodePathContextDto> findModulePath(Long moduleId) {
        NodePathContextDto dto = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName")))
                .from(nodeModule)
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeModule.nodeBusinessId))
                .where(nodeModule.id.eq(moduleId))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Map<Long, NodePathContextDto> findModulePaths(List<Long> moduleIds) {
        if (moduleIds == null || moduleIds.isEmpty()) {
            return Map.of();
        }
        List<NodePathContextDto> rows = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName")))
                .from(nodeModule)
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeModule.nodeBusinessId))
                .where(nodeModule.id.in(moduleIds))
                .fetch();
        Map<Long, NodePathContextDto> map = new HashMap<>();
        for (NodePathContextDto row : rows) {
            map.put(row.getModuleId(), row);
        }
        return map;
    }

    public Optional<NodePathContextDto> findWorkstreamPath(Long workstreamId) {
        NodePathContextDto dto = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName")))
                .from(nodeWorkstream)
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeWorkstream.nodeBusinessId))
                .where(nodeWorkstream.id.eq(workstreamId))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Map<Long, NodePathContextDto> findWorkstreamPaths(List<Long> workstreamIds) {
        if (workstreamIds == null || workstreamIds.isEmpty()) {
            return Map.of();
        }
        List<NodePathContextDto> rows = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName")))
                .from(nodeWorkstream)
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeWorkstream.nodeBusinessId))
                .where(nodeWorkstream.id.in(workstreamIds))
                .fetch();
        Map<Long, NodePathContextDto> map = new HashMap<>();
        for (NodePathContextDto row : rows) {
            map.put(row.getWorkstreamId(), row);
        }
        return map;
    }

    public Optional<NodePathContextDto> findProjectPath(Long projectId) {
        NodePathContextDto dto = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName"),
                        nodeProject.id.as("projectId"),
                        nodeProject.name.as("projectName")))
                .from(nodeProject)
                .leftJoin(nodeWorkstream).on(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeProject.nodeBusinessId))
                .where(nodeProject.id.eq(projectId))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Map<Long, NodePathContextDto> findProjectPaths(List<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return Map.of();
        }
        List<NodePathContextDto> rows = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName"),
                        nodeProject.id.as("projectId"),
                        nodeProject.name.as("projectName")))
                .from(nodeProject)
                .leftJoin(nodeWorkstream).on(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeProject.nodeBusinessId))
                .where(nodeProject.id.in(projectIds))
                .fetch();
        Map<Long, NodePathContextDto> map = new HashMap<>();
        for (NodePathContextDto row : rows) {
            map.put(row.getProjectId(), row);
        }
        return map;
    }

    public Optional<NodePathContextDto> findInitiativePath(Long initiativeId) {
        NodePathContextDto dto = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName"),
                        nodeProject.id.as("projectId"),
                        nodeProject.name.as("projectName"),
                        nodeInitiative.id.as("initiativeId"),
                        nodeInitiative.name.as("initiativeName")))
                .from(nodeInitiative)
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeInitiative.nodeBusinessId))
                .where(nodeInitiative.id.eq(initiativeId))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Map<Long, NodePathContextDto> findInitiativePaths(List<Long> initiativeIds) {
        if (initiativeIds == null || initiativeIds.isEmpty()) {
            return Map.of();
        }
        List<NodePathContextDto> rows = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName"),
                        nodeProject.id.as("projectId"),
                        nodeProject.name.as("projectName"),
                        nodeInitiative.id.as("initiativeId"),
                        nodeInitiative.name.as("initiativeName")))
                .from(nodeInitiative)
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeInitiative.nodeBusinessId))
                .where(nodeInitiative.id.in(initiativeIds))
                .fetch();
        Map<Long, NodePathContextDto> map = new HashMap<>();
        for (NodePathContextDto row : rows) {
            map.put(row.getInitiativeId(), row);
        }
        return map;
    }

    public Optional<NodePathContextDto> findMeasurePath(Long measureId) {
        NodePathContextDto dto = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName"),
                        nodeProject.id.as("projectId"),
                        nodeProject.name.as("projectName"),
                        nodeInitiative.id.as("initiativeId"),
                        nodeInitiative.name.as("initiativeName"),
                        nodeMeasure.id.as("measureId"),
                        nodeMeasure.name.as("measureName")))
                .from(nodeMeasure)
                .leftJoin(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeMeasure.nodeBusinessId))
                .where(nodeMeasure.id.eq(measureId))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Map<Long, NodePathContextDto> findMeasurePaths(List<Long> measureIds) {
        if (measureIds == null || measureIds.isEmpty()) {
            return Map.of();
        }
        List<NodePathContextDto> rows = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName"),
                        nodeProject.id.as("projectId"),
                        nodeProject.name.as("projectName"),
                        nodeInitiative.id.as("initiativeId"),
                        nodeInitiative.name.as("initiativeName"),
                        nodeMeasure.id.as("measureId"),
                        nodeMeasure.name.as("measureName")))
                .from(nodeMeasure)
                .leftJoin(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeMeasure.nodeBusinessId))
                .where(nodeMeasure.id.in(measureIds))
                .fetch();
        Map<Long, NodePathContextDto> map = new HashMap<>();
        for (NodePathContextDto row : rows) {
            map.put(row.getMeasureId(), row);
        }
        return map;
    }

    public Optional<NodePathContextDto> findBusinessPath(Long businessId) {
        NodePathContextDto dto = queryFactory
                .select(Projections.bean(NodePathContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName")))
                .from(nodeBusiness)
                .where(nodeBusiness.id.eq(businessId))
                .fetchOne();
        return Optional.ofNullable(dto);
    }
}
