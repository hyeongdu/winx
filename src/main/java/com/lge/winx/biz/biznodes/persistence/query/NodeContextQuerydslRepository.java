package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeBusiness.nodeBusiness;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeFolder.nodeFolder;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;
import static com.lge.winx.biz.measure.shared.persistence.entity.QNodeMeasure.nodeMeasure;

import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeContextQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Optional<NodeContextDto> findModuleContext(Long moduleId) {
        NodeContextDto dto = queryFactory
                .select(Projections.bean(NodeContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeModule.pmoId.as("pmoId"),
                        nodeModule.moduleLeaderId.as("moduleLeaderId"),
                        nodeModule.moduleControllerId.as("moduleControllerId"),
                        nodeModule.boardCoachId.as("boardCoachId")))
                .from(nodeModule)
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeModule.nodeBusinessId)
                        .and(nodeBusiness.isActive.isTrue()))
                .where(nodeModule.id.eq(moduleId)
                        .and(nodeModule.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Optional<NodeContextDto> findWorkstreamContext(Long workstreamId) {
        NodeContextDto dto = queryFactory
                .select(Projections.bean(NodeContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName"),
                        nodeFolder.id.as("folderId"),
                        nodeFolder.name.as("folderName"),
                        nodeModule.id.as("moduleId"),
                        nodeModule.name.as("moduleName"),
                        nodeWorkstream.id.as("workstreamId"),
                        nodeWorkstream.name.as("workstreamName"),
                        nodeWorkstream.isAuthInheritanceDetached.as("isAuthInheritanceDetached"),
                        nodeWorkstream.pmoId.as("pmoId"),
                        nodeWorkstream.moduleLeaderId.as("moduleLeaderId"),
                        nodeWorkstream.moduleControllerId.as("moduleControllerId"),
                        nodeWorkstream.boardCoachId.as("boardCoachId")))
                .from(nodeWorkstream)
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId)
                        .and(nodeModule.isActive.isTrue()))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeWorkstream.nodeBusinessId)
                        .and(nodeBusiness.isActive.isTrue()))
                .where(nodeWorkstream.id.eq(workstreamId)
                        .and(nodeWorkstream.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Optional<NodeContextDto> findProjectContext(Long projectId) {
        NodeContextDto dto = queryFactory
                .select(Projections.bean(NodeContextDto.class,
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
                        nodeProject.isAuthInheritanceDetached.as("isAuthInheritanceDetached"),
                        nodeProject.pmoId.as("pmoId"),
                        nodeProject.moduleLeaderId.as("moduleLeaderId"),
                        nodeProject.moduleControllerId.as("moduleControllerId"),
                        nodeProject.boardCoachId.as("boardCoachId")))
                .from(nodeProject)
                .leftJoin(nodeWorkstream).on(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)
                        .and(nodeWorkstream.isActive.isTrue()))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId)
                        .and(nodeModule.isActive.isTrue()))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeProject.nodeBusinessId)
                        .and(nodeBusiness.isActive.isTrue()))
                .where(nodeProject.id.eq(projectId)
                        .and(nodeProject.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Optional<NodeContextDto> findInitiativeContext(Long initiativeId) {
        NodeContextDto dto = queryFactory
                .select(Projections.bean(NodeContextDto.class,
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
                        nodeInitiative.isAuthInheritanceDetached.as("isAuthInheritanceDetached"),
                        nodeInitiative.pmoId.as("pmoId"),
                        nodeInitiative.moduleLeaderId.as("moduleLeaderId"),
                        nodeInitiative.moduleControllerId.as("moduleControllerId"),
                        nodeInitiative.boardCoachId.as("boardCoachId")))
                .from(nodeInitiative)
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId)
                        .and(nodeProject.isActive.isTrue()))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.isActive.isTrue().and(
                                nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                        .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId))))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId)
                        .and(nodeModule.isActive.isTrue()))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeInitiative.nodeBusinessId)
                        .and(nodeBusiness.isActive.isTrue()))
                .where(nodeInitiative.id.eq(initiativeId)
                        .and(nodeInitiative.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Optional<NodeContextDto> findMeasureContext(Long measureId) {
        NodeContextDto dto = queryFactory
                .select(Projections.bean(NodeContextDto.class,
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
                        nodeMeasure.name.as("measureName"),
                        nodeMeasure.isAuthInheritanceDetached.as("isAuthInheritanceDetached"),
                        nodeMeasure.pmoId.as("pmoId"),
                        nodeMeasure.moduleLeaderId.as("moduleLeaderId"),
                        nodeMeasure.moduleControllerId.as("moduleControllerId"),
                        nodeMeasure.boardCoachId.as("boardCoachId"),
                        nodeMeasure.measureOwnerId.as("measureOwnerId")))
                .from(nodeMeasure)
                .leftJoin(nodeInitiative).on(nodeInitiative.id.eq(nodeMeasure.nodeInitiativeId)
                        .and(nodeInitiative.isActive.isTrue()))
                .leftJoin(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId)
                        .and(nodeProject.isActive.isTrue()))
                .leftJoin(nodeWorkstream).on(
                        nodeWorkstream.isActive.isTrue().and(
                                nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                                        .or(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId))))
                .leftJoin(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId)
                        .and(nodeModule.isActive.isTrue()))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .leftJoin(nodeBusiness).on(nodeBusiness.id.eq(nodeMeasure.nodeBusinessId)
                        .and(nodeBusiness.isActive.isTrue()))
                .where(nodeMeasure.id.eq(measureId)
                        .and(nodeMeasure.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }

    public Optional<NodeContextDto> findBusinessContext(Long businessId) {
        NodeContextDto dto = queryFactory
                .select(Projections.bean(NodeContextDto.class,
                        nodeBusiness.id.as("businessId"),
                        nodeBusiness.name.as("businessName")))
                .from(nodeBusiness)
                .where(nodeBusiness.id.eq(businessId)
                        .and(nodeBusiness.isActive.isTrue()))
                .fetchOne();
        return Optional.ofNullable(dto);
    }
}
