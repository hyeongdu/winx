package com.lge.winx.biz.biznodes.persistence.query;

import static com.lge.winx.biz.biznodes.persistence.entity.QNodeFolder.nodeFolder;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeInitiative.nodeInitiative;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeModule.nodeModule;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeProject.nodeProject;
import static com.lge.winx.biz.biznodes.persistence.entity.QNodeWorkstream.nodeWorkstream;

import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeBusinessPathQuerydslRepository {

    private final JPAQueryFactory queryFactory;

    public Long findBusinessIdByFolderId(Long folderId) {
        return queryFactory
                .select(nodeFolder.nodeBusinessId)
                .from(nodeFolder)
                .where(nodeFolder.id.eq(folderId)
                        .and(nodeFolder.isActive.isTrue()))
                .fetchOne();
    }

    public Long findBusinessIdByModuleId(Long moduleId) {
        return queryFactory
                .select(nodeModule.nodeBusinessId.coalesce(nodeFolder.nodeBusinessId))
                .from(nodeModule)
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .where(nodeModule.id.eq(moduleId)
                        .and(nodeModule.isActive.isTrue()))
                .fetchOne();
    }

    public Long findBusinessIdByWorkstreamId(Long workstreamId) {
        return queryFactory
                .select(nodeModule.nodeBusinessId.coalesce(nodeFolder.nodeBusinessId))
                .from(nodeWorkstream)
                .join(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId)
                        .and(nodeModule.isActive.isTrue()))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .where(nodeWorkstream.id.eq(workstreamId)
                        .and(nodeWorkstream.isActive.isTrue()))
                .fetchOne();
    }

    public Long findBusinessIdByProjectId(Long projectId) {
        return queryFactory
                .select(nodeModule.nodeBusinessId.coalesce(nodeFolder.nodeBusinessId))
                .from(nodeProject)
                .join(nodeWorkstream).on(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)
                        .and(nodeWorkstream.isActive.isTrue()))
                .join(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId)
                        .and(nodeModule.isActive.isTrue()))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .where(nodeProject.id.eq(projectId)
                        .and(nodeProject.isActive.isTrue()))
                .fetchOne();
    }

    public Long findBusinessIdByInitiativeId(Long initiativeId) {
        Long byProject = queryFactory
                .select(nodeModule.nodeBusinessId.coalesce(nodeFolder.nodeBusinessId))
                .from(nodeInitiative)
                .join(nodeProject).on(nodeProject.id.eq(nodeInitiative.nodeProjectId)
                        .and(nodeProject.isActive.isTrue()))
                .join(nodeWorkstream).on(nodeWorkstream.id.eq(nodeProject.nodeWorkstreamId)
                        .and(nodeWorkstream.isActive.isTrue()))
                .join(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId)
                        .and(nodeModule.isActive.isTrue()))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .where(nodeInitiative.id.eq(initiativeId)
                        .and(nodeInitiative.isActive.isTrue())
                        .and(nodeInitiative.nodeProjectId.isNotNull()))
                .fetchOne();
        if (byProject != null) {
            return byProject;
        }
        return queryFactory
                .select(nodeModule.nodeBusinessId.coalesce(nodeFolder.nodeBusinessId))
                .from(nodeInitiative)
                .join(nodeWorkstream).on(nodeWorkstream.id.eq(nodeInitiative.nodeWorkstreamId)
                        .and(nodeWorkstream.isActive.isTrue()))
                .join(nodeModule).on(nodeModule.id.eq(nodeWorkstream.nodeModuleId)
                        .and(nodeModule.isActive.isTrue()))
                .leftJoin(nodeFolder).on(nodeFolder.id.eq(nodeModule.nodeFolderId)
                        .and(nodeFolder.isActive.isTrue()))
                .where(nodeInitiative.id.eq(initiativeId)
                        .and(nodeInitiative.isActive.isTrue())
                        .and(nodeInitiative.nodeWorkstreamId.isNotNull()))
                .fetchOne();
    }
}
